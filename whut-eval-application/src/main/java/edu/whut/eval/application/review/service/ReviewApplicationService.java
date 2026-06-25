package edu.whut.eval.application.review.service;

import edu.whut.eval.application.auth.AuthorizationPermissionCodes;
import edu.whut.eval.application.auth.model.ApplicationResourceContext;
import edu.whut.eval.application.auth.model.ScopeAccessDecision;
import edu.whut.eval.domain.auth.model.UserAuthorizationContext;
import edu.whut.eval.application.auth.service.ResourceScopeAccessEvaluator;
import edu.whut.eval.application.auth.service.UserAuthorizationContextAssembler;
import edu.whut.eval.application.review.command.ApproveApplicationCommand;
import edu.whut.eval.application.review.command.BatchApproveCommand;
import edu.whut.eval.application.review.command.RejectApplicationCommand;
import edu.whut.eval.application.review.command.ReturnApplicationCommand;
import edu.whut.eval.application.review.event.ApplicationApprovedEvent;
import edu.whut.eval.application.review.query.BatchApproveResult;
import edu.whut.eval.application.review.query.GradeMetaView;
import edu.whut.eval.application.review.query.ReviewActionResult;
import edu.whut.eval.application.review.query.ReviewApplicationListView;
import edu.whut.eval.application.review.query.ReviewAttachmentView;
import edu.whut.eval.application.review.query.ReviewDetailView;
import edu.whut.eval.application.review.query.ReviewLogView;
import edu.whut.eval.application.review.query.ReviewWorkbenchView;
import edu.whut.eval.common.exception.AccessDeniedAppException;
import edu.whut.eval.domain.application.query.ApplicationAccessContext;
import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;
import edu.whut.eval.domain.review.query.ReviewApplicationSummary;
import edu.whut.eval.domain.review.query.ReviewOrgUnitMeta;
import edu.whut.eval.domain.review.repository.ReviewQueryRepository;
import edu.whut.eval.domain.review.repository.UserLookupRepository;
import edu.whut.eval.domain.shared.PageResult;
import edu.whut.eval.common.exception.ConflictException;
import edu.whut.eval.common.exception.ResourceNotFoundException;
import edu.whut.eval.common.exception.ValidationException;
import edu.whut.eval.domain.application.model.ApplicationSubmission;
import edu.whut.eval.domain.application.model.AttachmentRef;
import edu.whut.eval.domain.application.repository.ApplicationSubmissionRepository;
import edu.whut.eval.domain.org.model.OrgUnit;
import edu.whut.eval.domain.org.repository.OrgUnitLookupRepository;
import edu.whut.eval.domain.review.model.ReviewAction;
import edu.whut.eval.domain.review.model.ReviewLog;
import edu.whut.eval.domain.review.repository.ReviewLogRepository;
import edu.whut.eval.common.log.AppLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 审核应用服务。
 * 负责审核动作的编排：权限校验 → 范围评估 → 聚合加载 → 状态转换 → 审计日志 → 事件发布。
 */
@Service
public class ReviewApplicationService {

    private static final Logger logger = LoggerFactory.getLogger(ReviewApplicationService.class);
    private static final DateTimeFormatter REVIEWED_AT_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private static final String DEFAULT_REVIEW_ROLE = "REVIEWER";

    private final UserAuthorizationContextAssembler userAuthorizationContextAssembler;
    private final ApplicationSubmissionRepository applicationSubmissionRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final ResourceScopeAccessEvaluator resourceScopeAccessEvaluator;
    private final OrgUnitLookupRepository orgUnitLookupRepository;
    private final UserLookupRepository userLookupRepository;
    private final ReviewQueryRepository reviewQueryRepository;
    private final FileAccessService fileAccessService;
    private final ApplicationEventPublisher applicationEventPublisher;

    public ReviewApplicationService(UserAuthorizationContextAssembler userAuthorizationContextAssembler,
                                    ApplicationSubmissionRepository applicationSubmissionRepository,
                                    ReviewLogRepository reviewLogRepository,
                                    ResourceScopeAccessEvaluator resourceScopeAccessEvaluator,
                                    OrgUnitLookupRepository orgUnitLookupRepository,
                                    UserLookupRepository userLookupRepository,
                                    ReviewQueryRepository reviewQueryRepository,
                                    FileAccessService fileAccessService,
                                    ApplicationEventPublisher applicationEventPublisher) {
        this.userAuthorizationContextAssembler = userAuthorizationContextAssembler;
        this.applicationSubmissionRepository = applicationSubmissionRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.resourceScopeAccessEvaluator = resourceScopeAccessEvaluator;
        this.orgUnitLookupRepository = orgUnitLookupRepository;
        this.userLookupRepository = userLookupRepository;
        this.reviewQueryRepository = reviewQueryRepository;
        this.fileAccessService = fileAccessService;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    /**
     * 审批通过。
     */
    @Transactional
    public ReviewActionResult approve(ApproveApplicationCommand command) {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);
        ApplicationSubmission submission = loadAndCheckScope(command.getApplicationId(), auth);
        String reviewRole = resolveReviewRole(auth);
        ApplicationSubmission approved = applicationSubmissionRepository.saveStatusOnly(
                submission.approve(requiredExpectedVersion(command.getExpectedVersion()))
        );
        ReviewLog log = reviewLogRepository.save(new ReviewLog(
                null,
                approved.getApplicationId(),
                ReviewAction.APPROVE,
                auth.getUserId(),
                reviewRole,
                command.getComment(),
                Instant.now()
        ));
        AppLog.info(logger, "review.application.approved",
                "applicationId", approved.getApplicationId(),
                "reviewerId", auth.getUserId(),
                "reviewRole", reviewRole);
        applicationEventPublisher.publishEvent(new ApplicationApprovedEvent(
                this,
                approved.getApplicationId(),
                approved.getCategoryCode(),
                approved.getItemCode(),
                approved.getApplicantUserId(),
                approved.getOrgUnitId(),
                approved.getAcademicYear(),
                Instant.now()
        ));
        return toActionResult(approved, log);
    }

    /**
     * 批量审批通过。
     * 逐条处理，单条失败不中断整批。整批固定返回 200。
     *
     * <p>请求级校验（applicationIds 非空、无重复）失败抛 {@link ValidationException} → 400。
     * 请求级鉴权失败抛 {@link AccessDeniedAppException} → 403。
     * 单条失败以 {@code failedItems} 明细返回，不抛异常。</p>
     */
    @Transactional
    public BatchApproveResult batchApprove(BatchApproveCommand command) {
        List<Long> applicationIds = command.getApplicationIds();
        if (applicationIds == null || applicationIds.isEmpty()) {
            throw new ValidationException("至少传入一条申请 ID");
        }
        if (hasDuplicates(applicationIds)) {
            throw new ValidationException("批量请求内不允许重复 ID");
        }

        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);

        String reviewRole = resolveReviewRole(auth);
        int totalCount = applicationIds.size();
        int successCount = 0;
        List<BatchApproveResult.FailedItem> failedItems = new ArrayList<>();

        for (Long appId : applicationIds) {
            try {
                ApplicationSubmission submission = loadAndCheckScope(appId, auth);
                ApplicationSubmission approved = applicationSubmissionRepository.saveStatusOnly(
                        submission.approve(submission.getVersion())
                );
                ReviewLog log = reviewLogRepository.save(new ReviewLog(
                        null,
                        approved.getApplicationId(),
                        ReviewAction.APPROVE,
                        auth.getUserId(),
                        reviewRole,
                        command.getComment(),
                        Instant.now()
                ));
                AppLog.info(logger, "review.batch-approve.item-succeeded",
                        "applicationId", approved.getApplicationId(),
                        "reviewerId", auth.getUserId(),
                        "reviewRole", reviewRole);
                applicationEventPublisher.publishEvent(new ApplicationApprovedEvent(
                        this,
                        approved.getApplicationId(),
                        approved.getCategoryCode(),
                        approved.getItemCode(),
                        approved.getApplicantUserId(),
                        approved.getOrgUnitId(),
                        approved.getAcademicYear(),
                        Instant.now()
                ));
                successCount++;
            } catch (ResourceNotFoundException e) {
                failedItems.add(new BatchApproveResult.FailedItem(
                        appId, "RES-4040", "申请不存在"));
                AppLog.warn(logger, "review.batch-approve.item-failed",
                        "applicationId", appId, "code", "RES-4040");
            } catch (AccessDeniedAppException e) {
                failedItems.add(new BatchApproveResult.FailedItem(
                        appId, "AUTH-4030", "无权限审批该申请"));
                AppLog.warn(logger, "review.batch-approve.item-failed",
                        "applicationId", appId, "code", "AUTH-4030");
            } catch (ConflictException e) {
                failedItems.add(new BatchApproveResult.FailedItem(
                        appId, "BIZ-4090", e.getMessage()));
                AppLog.warn(logger, "review.batch-approve.item-failed",
                        "applicationId", appId, "code", "BIZ-4090",
                        "reason", e.getMessage());
            } catch (Exception e) {
                failedItems.add(new BatchApproveResult.FailedItem(
                        appId, "SYS-5000", "系统处理异常"));
                AppLog.error(logger, e, "review.batch-approve.item-failed",
                        "applicationId", appId, "code", "SYS-5000",
                        "error", e.getMessage());
            }
        }

        int failedCount = totalCount - successCount;
        String processedAt = REVIEWED_AT_FORMATTER.format(Instant.now());
        return new BatchApproveResult(totalCount, successCount, failedCount, failedItems, processedAt);
    }

    private boolean hasDuplicates(List<Long> ids) {
        return ids.size() != new HashSet<>(ids).size();
    }

    /**
     * 审核工作台摘要。
     * 返回待审数 + 今日审核动作统计。
     */
    public ReviewWorkbenchView getWorkbenchSummary() {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.REVIEW_TASK_VIEW);

        ApplicationAccessContext accessContext = new ApplicationAccessContext(
                auth.getUserId(), auth.getUserNo(), auth.getUserName(),
                auth.getIdentity(), auth.getRoles(), auth.getAuthorities(),
                auth.getScopeRules(), AuthorizationPermissionCodes.REVIEW_TASK_VIEW
        );
        long pendingCount = reviewQueryRepository.countByStatus(accessContext, "SUBMITTED");

        Map<String, Integer> todayCounts = reviewLogRepository.countTodayActions(auth.getUserId());
        int approvedToday = todayCounts.getOrDefault("APPROVE", 0);
        int returnedToday = todayCounts.getOrDefault("RETURN", 0);
        int rejectedToday = todayCounts.getOrDefault("REJECT", 0);
        int processedToday = approvedToday + returnedToday + rejectedToday;

        return new ReviewWorkbenchView(
                (int) pendingCount, approvedToday, returnedToday, rejectedToday, processedToday
        );
    }

    /**
     * 获取审核列表页可用的年级/组织过滤元数据。
     */
    public GradeMetaView getGradeMeta() {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.REVIEW_TASK_VIEW);

        ApplicationAccessContext accessContext = new ApplicationAccessContext(
                auth.getUserId(), auth.getUserNo(), auth.getUserName(),
                auth.getIdentity(), auth.getRoles(), auth.getAuthorities(),
                auth.getScopeRules(), AuthorizationPermissionCodes.REVIEW_TASK_VIEW
        );

        List<String> gradeList = reviewQueryRepository.getAccessibleAcademicYears(accessContext);
        List<ReviewOrgUnitMeta> orgMetaList = reviewQueryRepository.getAccessibleOrgUnits(accessContext);

        List<GradeMetaView.OrgUnitMeta> orgUnitList = orgMetaList.stream()
                .map(m -> new GradeMetaView.OrgUnitMeta(m.orgUnitId(), m.orgUnitName(), m.orgUnitType()))
                .toList();

        Long defaultOrgUnitId = orgUnitList.isEmpty() ? null : orgUnitList.get(0).getOrgUnitId();

        return new GradeMetaView(gradeList, orgUnitList, defaultOrgUnitId);
    }

    /**
     * 退回补充。
     */
    @Transactional
    public ReviewActionResult returnApplication(ReturnApplicationCommand command) {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);
        if (command.getReason() == null || command.getReason().isBlank()) {
            throw new ValidationException("退回原因不能为空");
        }
        ApplicationSubmission submission = loadAndCheckScope(command.getApplicationId(), auth);
        String reviewRole = resolveReviewRole(auth);
        ApplicationSubmission returned = applicationSubmissionRepository.saveStatusOnly(
                submission.returnForRevision(requiredExpectedVersion(command.getExpectedVersion()))
        );
        ReviewLog log = reviewLogRepository.save(new ReviewLog(
                null,
                returned.getApplicationId(),
                ReviewAction.RETURN,
                auth.getUserId(),
                reviewRole,
                command.getReason(),
                Instant.now()
        ));
        AppLog.info(logger, "review.application.returned",
                "applicationId", returned.getApplicationId(),
                "reviewerId", auth.getUserId(),
                "reviewRole", reviewRole);
        return toActionResult(returned, log);
    }

    /**
     * 审批拒绝。
     */
    @Transactional
    public ReviewActionResult reject(RejectApplicationCommand command) {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);
        if (command.getReason() == null || command.getReason().isBlank()) {
            throw new ValidationException("拒绝原因不能为空");
        }
        ApplicationSubmission submission = loadAndCheckScope(command.getApplicationId(), auth);
        String reviewRole = resolveReviewRole(auth);
        ApplicationSubmission rejected = applicationSubmissionRepository.saveStatusOnly(
                submission.reject(requiredExpectedVersion(command.getExpectedVersion()))
        );
        ReviewLog log = reviewLogRepository.save(new ReviewLog(
                null,
                rejected.getApplicationId(),
                ReviewAction.REJECT,
                auth.getUserId(),
                reviewRole,
                command.getReason(),
                Instant.now()
        ));
        AppLog.info(logger, "review.application.rejected",
                "applicationId", rejected.getApplicationId(),
                "reviewerId", auth.getUserId(),
                "reviewRole", reviewRole);
        return toActionResult(rejected, log);
    }

    /**
     * 查询审核轨迹。
     * 鉴权 + 范围校验后返回该申请的全部审核记录，含审核人姓名。
     */
    public List<ReviewLogView> getReviewLogs(Long applicationId) {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);
        ApplicationSubmission submission = loadAndCheckScope(applicationId, auth);

        List<ReviewLog> logs = reviewLogRepository.findByApplicationId(submission.getApplicationId());

        Set<Long> reviewerIds = logs.stream()
                .map(ReviewLog::getReviewerId)
                .collect(Collectors.toSet());
        Map<Long, String> nameMap = userLookupRepository.findUserNames(reviewerIds);

        return logs.stream()
                .map(log -> new ReviewLogView(
                        log.getReviewLogId(),
                        log.getAction().getDisplayName(),
                        log.getReviewerId(),
                        nameMap.getOrDefault(log.getReviewerId(), "未知"),
                        log.getReviewRole(),
                        log.getReason(),
                        REVIEWED_AT_FORMATTER.format(log.getReviewedAt())
                ))
                .toList();
    }

    /**
     * 查询审核详情。
     * 鉴权 + 范围校验后组装申请主体、申请人信息、附件列表、审核轨迹和可执行动作。
     */
    public ReviewDetailView getReviewDetail(Long applicationId) {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);
        ApplicationSubmission submission = loadAndCheckScope(applicationId, auth);

        OrgUnit orgUnit = orgUnitLookupRepository.findById(submission.getOrgUnitId()).orElse(null);
        String orgUnitName = orgUnit != null ? orgUnit.unitName() : "未知组织";

        ReviewDetailView.ApplicationInfo applicationInfo = new ReviewDetailView.ApplicationInfo(
                submission.getApplicationId(),
                submission.getTitle(),
                submission.getDescription(),
                submission.getCategoryCode(),
                submission.getItemCode(),
                submission.getAcademicYear(),
                submission.getTerm(),
                submission.getStatus().name(),
                submission.getVersion(),
                submission.getSubmittedAt() != null ? REVIEWED_AT_FORMATTER.format(submission.getSubmittedAt()) : null,
                submission.getCreatedAt() != null ? REVIEWED_AT_FORMATTER.format(submission.getCreatedAt()) : null,
                submission.getUpdatedAt() != null ? REVIEWED_AT_FORMATTER.format(submission.getUpdatedAt()) : null
        );

        Map<Long, String> applicantNameMap = userLookupRepository.findUserNames(
                Set.of(submission.getApplicantUserId()));
        String applicantUserName = applicantNameMap.getOrDefault(
                submission.getApplicantUserId(), "未知");
        Map<Long, String> applicantNoMap = userLookupRepository.findUserNos(
                Set.of(submission.getApplicantUserId()));
        String applicantUserNo = applicantNoMap.getOrDefault(
                submission.getApplicantUserId(), null);

        ReviewDetailView.ApplicantInfo applicantInfo = new ReviewDetailView.ApplicantInfo(
                submission.getApplicantUserId(),
                applicantUserName,
                applicantUserNo,
                submission.getOrgUnitId(),
                orgUnitName
        );

        List<ReviewDetailView.AttachmentInfo> attachmentInfos = submission.getEvidenceAttachments().stream()
                .map(att -> new ReviewDetailView.AttachmentInfo(
                        att.getFileId(),
                        att.getOriginalFilename(),
                        att.getContentType(),
                        att.getSize(),
                        "APPLICATION_ATTACHMENT"
                ))
                .toList();

        List<ReviewLog> logs = reviewLogRepository.findByApplicationId(submission.getApplicationId());
        Set<Long> reviewerIds = logs.stream()
                .map(ReviewLog::getReviewerId)
                .collect(Collectors.toSet());
        Map<Long, String> nameMap = userLookupRepository.findUserNames(reviewerIds);

        List<ReviewLogView> reviewLogViews = logs.stream()
                .map(log -> new ReviewLogView(
                        log.getReviewLogId(),
                        log.getAction().getDisplayName(),
                        log.getReviewerId(),
                        nameMap.getOrDefault(log.getReviewerId(), "未知"),
                        log.getReviewRole(),
                        log.getReason(),
                        REVIEWED_AT_FORMATTER.format(log.getReviewedAt())
                ))
                .toList();

        List<String> allowedActions = submission.getStatus().reviewable()
                ? List.of("APPROVE", "RETURN", "REJECT")
                : List.of();

        return new ReviewDetailView(applicationInfo, applicantInfo, attachmentInfos, reviewLogViews, allowedActions);
    }

    /**
     * 查询申请附件及其访问 URL。
     * 鉴权 + 范围校验后从聚合取附件列表，不信任前端传参。
     */
    public List<ReviewAttachmentView> getAttachments(Long applicationId) {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);
        ApplicationSubmission submission = loadAndCheckScope(applicationId, auth);

        List<AttachmentRef> attachments = submission.getEvidenceAttachments();
        if (attachments.isEmpty()) {
            return List.of();
        }

        Set<String> fileIds = attachments.stream()
                .map(AttachmentRef::getFileId)
                .collect(Collectors.toSet());
        Map<String, FileAccessDescriptor> accessMap = fileAccessService.resolveAccessUrls(fileIds);

        return attachments.stream()
                .map(att -> {
                    FileAccessDescriptor descriptor = accessMap.get(att.getFileId());
                    String accessUrl = descriptor != null ? descriptor.getAccessUrl() : null;
                    String accessMode = descriptor != null ? descriptor.getAccessMode() : null;
                    String expiresAt = descriptor != null && descriptor.getExpiresAt() != null
                            ? REVIEWED_AT_FORMATTER.format(descriptor.getExpiresAt()) : null;
                    return new ReviewAttachmentView(
                            att.getFileId(),
                            att.getOriginalFilename(),
                            att.getContentType(),
                            att.getSize(),
                            "APPLICATION_ATTACHMENT",
                            accessUrl,
                            accessMode,
                            expiresAt
                    );
                })
                .toList();
    }

    /**
     * 分页查询审核列表。
     * 鉴权后通过 A 组四阶段范围管线生成 SQL 范围条件，与业务过滤条件 AND 组合后分页查询。
     */
    public PageResult<ReviewApplicationListView> pageReviewApplications(ReviewApplicationPageQuery query) {
        UserAuthorizationContext auth = userAuthorizationContextAssembler.requiredAuthorizationContext();
        ensurePermissionGranted(auth, AuthorizationPermissionCodes.APPLICATION_REVIEW);

        ApplicationAccessContext accessContext = toAccessContext(auth);
        PageResult<ReviewApplicationSummary> pageResult = reviewQueryRepository.pageAccessibleApplications(
                accessContext, query);

        List<ReviewApplicationListView> views = pageResult.records().stream()
                .map(this::toListView)
                .toList();
        return new PageResult<>(pageResult.total(), views);
    }

    /**
     * 把运行时认证上下文转换为领域查询侧使用的访问上下文。
     */
    private ApplicationAccessContext toAccessContext(UserAuthorizationContext auth) {
        return new ApplicationAccessContext(
                auth.getUserId(),
                auth.getUserNo(),
                auth.getUserName(),
                auth.getIdentity(),
                auth.getRoles(),
                auth.getAuthorities(),
                auth.getScopeRules(),
                AuthorizationPermissionCodes.APPLICATION_REVIEW
        );
    }

    /**
     * 把领域查询结果映射为对外视图。
     */
    private ReviewApplicationListView toListView(ReviewApplicationSummary summary) {
        return new ReviewApplicationListView(
                summary.applicationId(),
                summary.applicantUserId(),
                summary.applicantUserName(),
                summary.applicantUserNo(),
                summary.orgUnitId(),
                summary.orgUnitName(),
                summary.categoryCode(),
                summary.itemCode(),
                summary.title(),
                summary.status(),
                summary.submittedAt() != null ? REVIEWED_AT_FORMATTER.format(summary.submittedAt()) : null,
                summary.currentReviewNode()
        );
    }

    /**
     * 加载申请并做单条资源范围校验。
     * 将 org_unit 的 code 路径转换为 ID 路径，以适配 matchesOrgSubtree 的 ID 段匹配语义。
     */
    private ApplicationSubmission loadAndCheckScope(Long applicationId, UserAuthorizationContext auth) {
        ApplicationSubmission submission = applicationSubmissionRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("申请不存在"));
        String orgPath = buildIdBasedOrgPath(submission.getOrgUnitId());
        ApplicationResourceContext resourceContext = new ApplicationResourceContext(
                submission.getApplicationId(),
                submission.getApplicantUserId(),
                submission.getOrgUnitId(),
                orgPath,
                submission.getCategoryCode(),
                submission.getItemCode()
        );
        ScopeAccessDecision decision = resourceScopeAccessEvaluator.canAccessApplication(
                auth, AuthorizationPermissionCodes.APPLICATION_REVIEW, resourceContext);
        if (!decision.isAllowed()) {
            throw new AccessDeniedAppException("当前审核人无权限访问该申请");
        }
        return submission;
    }

    /**
     * 从当前组织单元向上递归父节点，构建根到叶的 ID 路径（如 /2001/2002/2005/2010/），
     * 供 matchesOrgSubtree 按 ID 段进行包含匹配。
     */
    private String buildIdBasedOrgPath(Long orgUnitId) {
        if (orgUnitId == null) {
            return null;
        }
        java.util.ArrayList<Long> idChain = new java.util.ArrayList<>();
        Long currentId = orgUnitId;
        while (currentId != null) {
            idChain.add(currentId);
            OrgUnit orgUnit = orgUnitLookupRepository.findById(currentId).orElse(null);
            currentId = orgUnit != null ? orgUnit.parentId() : null;
        }
        StringBuilder path = new StringBuilder("/");
        for (int i = idChain.size() - 1; i >= 0; i--) {
            path.append(idChain.get(i)).append("/");
        }
        return path.toString();
    }

    private void ensurePermissionGranted(UserAuthorizationContext authorizationContext, String permissionCode) {
        if (!authorizationContext.hasAuthority(permissionCode)) {
            throw new AccessDeniedAppException("当前用户无审核权限");
        }
    }

    /**
     * 解析审核人角色：取用户角色中第一个非 "student" 的角色，若无则默认为 "REVIEWER"。
     */
    private String resolveReviewRole(UserAuthorizationContext auth) {
        if (auth.getRoles() == null || auth.getRoles().isEmpty()) {
            return DEFAULT_REVIEW_ROLE;
        }
        return auth.getRoles().stream()
                .filter(role -> !"student".equalsIgnoreCase(role))
                .findFirst()
                .orElse(DEFAULT_REVIEW_ROLE);
    }

    private long requiredExpectedVersion(Long expectedVersion) {
        if (expectedVersion == null) {
            throw new ValidationException("expectedVersion 不能为空");
        }
        return expectedVersion;
    }

    private ReviewActionResult toActionResult(ApplicationSubmission submission, ReviewLog log) {
        return new ReviewActionResult(
                submission.getApplicationId(),
                submission.getStatus().name(),
                submission.getVersion(),
                log.getReviewLogId(),
                REVIEWED_AT_FORMATTER.format(log.getReviewedAt())
        );
    }
}
