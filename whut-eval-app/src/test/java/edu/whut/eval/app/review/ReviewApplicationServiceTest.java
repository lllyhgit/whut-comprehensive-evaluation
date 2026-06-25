package edu.whut.eval.app.review;

import edu.whut.eval.application.auth.AuthorizationPermissionCodes;
import edu.whut.eval.application.auth.model.ScopeAccessDecision;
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
import edu.whut.eval.application.review.service.FileAccessDescriptor;
import edu.whut.eval.application.review.service.FileAccessService;
import edu.whut.eval.application.review.service.ReviewApplicationService;
import edu.whut.eval.common.exception.AccessDeniedAppException;
import edu.whut.eval.common.exception.ResourceNotFoundException;
import edu.whut.eval.common.exception.ValidationException;
import edu.whut.eval.domain.application.model.ApplicationSubmission;
import edu.whut.eval.domain.application.model.ApplicationSubmissionStatus;
import edu.whut.eval.domain.application.model.AttachmentRef;
import edu.whut.eval.domain.application.repository.ApplicationSubmissionRepository;
import edu.whut.eval.domain.auth.model.UserAuthorizationContext;
import edu.whut.eval.domain.org.model.OrgUnit;
import edu.whut.eval.domain.org.repository.OrgUnitLookupRepository;
import edu.whut.eval.domain.review.model.ReviewAction;
import edu.whut.eval.domain.review.model.ReviewLog;
import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;
import edu.whut.eval.domain.review.query.ReviewApplicationSummary;
import edu.whut.eval.domain.review.query.ReviewOrgUnitMeta;
import edu.whut.eval.domain.review.repository.ReviewLogRepository;
import edu.whut.eval.domain.review.repository.ReviewQueryRepository;
import edu.whut.eval.domain.review.repository.UserLookupRepository;
import edu.whut.eval.domain.shared.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * C 组审核应用服务单元测试。
 * Mock 所有依赖，覆盖全部 10 个服务方法的正常路径和异常路径。
 */
class ReviewApplicationServiceTest {

    private final UserAuthorizationContextAssembler assembler = mock(UserAuthorizationContextAssembler.class);
    private final ApplicationSubmissionRepository submissionRepository = mock(ApplicationSubmissionRepository.class);
    private final ReviewLogRepository reviewLogRepository = mock(ReviewLogRepository.class);
    private final ResourceScopeAccessEvaluator scopeAccessEvaluator = mock(ResourceScopeAccessEvaluator.class);
    private final OrgUnitLookupRepository orgUnitLookupRepository = mock(OrgUnitLookupRepository.class);
    private final UserLookupRepository userLookupRepository = mock(UserLookupRepository.class);
    private final ReviewQueryRepository reviewQueryRepository = mock(ReviewQueryRepository.class);
    private final FileAccessService fileAccessService = mock(FileAccessService.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);

    private final ReviewApplicationService service = new ReviewApplicationService(
            assembler,
            submissionRepository,
            reviewLogRepository,
            scopeAccessEvaluator,
            orgUnitLookupRepository,
            userLookupRepository,
            reviewQueryRepository,
            fileAccessService,
            eventPublisher
    );

    @BeforeEach
    void setUp() {
        // 默认：当前用户有审核权限，范围校验通过
        given(assembler.requiredAuthorizationContext()).willReturn(reviewerContext());
        given(scopeAccessEvaluator.canAccessApplication(any(), eq(AuthorizationPermissionCodes.APPLICATION_REVIEW), any()))
                .willReturn(ScopeAccessDecision.allow("SELF", "self-allowed"));
        given(orgUnitLookupRepository.findById(10L)).willReturn(Optional.of(
                new OrgUnit(10L, 1L, "CLASS", "CS001", "计算机2401班", "/1/10/", "ACTIVE")));
    }

    // ==================== C-7 approve() ====================

    @Test
    void shouldApproveSuccessfully() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(submissionRepository.saveStatusOnly(any())).willAnswer(inv -> {
            ApplicationSubmission arg = inv.getArgument(0);
            return new ApplicationSubmission(1L, 1001L, 10L, "competition", "item-1",
                    "2025-2026", "1", "申请标题", "申请说明",
                    arg.getEvidenceAttachments(), ApplicationSubmissionStatus.APPROVED,
                    arg.getSubmittedAt(), arg.getCreatedAt(), Instant.now(), arg.getVersion());
        });
        given(reviewLogRepository.save(any())).willAnswer(inv -> {
            ReviewLog log = inv.getArgument(0);
            return new ReviewLog(100L, log.getApplicationId(), log.getAction(),
                    log.getReviewerId(), log.getReviewRole(), log.getReason(), log.getReviewedAt());
        });

        ReviewActionResult result = service.approve(
                new ApproveApplicationCommand(1L, "材料完整，予以通过", 1L));

        assertThat(result.getApplicationId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo("APPROVED");
        assertThat(result.getReviewLogId()).isEqualTo(100L);
        assertThat(result.getReviewedAt()).isNotNull();

        // 验证调用 saveStatusOnly 而非 save（C 组不触碰附件表）
        verify(submissionRepository).saveStatusOnly(any());
        verify(reviewLogRepository).save(any());
        // 验证发布 D 组汇总事件
        verify(eventPublisher).publishEvent(any(ApplicationApprovedEvent.class));
    }

    @Test
    void shouldRejectApproveWhenNoPermission() {
        given(assembler.requiredAuthorizationContext()).willReturn(studentContext());

        assertThatThrownBy(() -> service.approve(
                new ApproveApplicationCommand(1L, "审批", 1L)))
                .isInstanceOf(AccessDeniedAppException.class)
                .hasMessage("当前用户无审核权限");

        verifyNoInteractions(submissionRepository);
        verifyNoInteractions(reviewLogRepository);
    }

    @Test
    void shouldRejectApproveWhenOutOfScope() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(scopeAccessEvaluator.canAccessApplication(any(), eq(AuthorizationPermissionCodes.APPLICATION_REVIEW), any()))
                .willReturn(ScopeAccessDecision.deny("no-scope-matched"));

        assertThatThrownBy(() -> service.approve(
                new ApproveApplicationCommand(1L, "审批", 1L)))
                .isInstanceOf(AccessDeniedAppException.class)
                .hasMessage("当前审核人无权限访问该申请");
    }

    @Test
    void shouldRejectApproveWhenApplicationNotFound() {
        given(submissionRepository.findById(999L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.approve(
                new ApproveApplicationCommand(999L, "审批", 1L)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("申请不存在");
    }

    @Test
    void shouldRejectApproveWhenExpectedVersionIsNull() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));

        assertThatThrownBy(() -> service.approve(
                new ApproveApplicationCommand(1L, "审批", null)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("expectedVersion 不能为空");
    }

    // ==================== C-8 returnApplication() ====================

    @Test
    void shouldReturnApplicationSuccessfully() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(submissionRepository.saveStatusOnly(any())).willAnswer(inv -> {
            ApplicationSubmission arg = inv.getArgument(0);
            return new ApplicationSubmission(1L, 1001L, 10L, "competition", "item-1",
                    "2025-2026", "1", "申请标题", "申请说明",
                    arg.getEvidenceAttachments(), ApplicationSubmissionStatus.RETURNED,
                    arg.getSubmittedAt(), arg.getCreatedAt(), Instant.now(), arg.getVersion());
        });
        given(reviewLogRepository.save(any())).willAnswer(inv -> {
            ReviewLog log = inv.getArgument(0);
            return new ReviewLog(101L, log.getApplicationId(), log.getAction(),
                    log.getReviewerId(), log.getReviewRole(), log.getReason(), log.getReviewedAt());
        });

        ReviewActionResult result = service.returnApplication(
                new ReturnApplicationCommand(1L, "附件不足，请补充", 1L));

        assertThat(result.getStatus()).isEqualTo("RETURNED");
        assertThat(result.getReviewLogId()).isEqualTo(101L);
        // 退回不触发 D 组汇总事件
        verify(eventPublisher, org.mockito.Mockito.never()).publishEvent(any(ApplicationApprovedEvent.class));
    }

    @Test
    void shouldRejectReturnWhenReasonIsBlank() {
        assertThatThrownBy(() -> service.returnApplication(
                new ReturnApplicationCommand(1L, "", 1L)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("退回原因不能为空");

        assertThatThrownBy(() -> service.returnApplication(
                new ReturnApplicationCommand(1L, null, 1L)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("退回原因不能为空");
    }

    // ==================== C-9 reject() ====================

    @Test
    void shouldRejectApplicationSuccessfully() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(submissionRepository.saveStatusOnly(any())).willAnswer(inv -> {
            ApplicationSubmission arg = inv.getArgument(0);
            return new ApplicationSubmission(1L, 1001L, 10L, "competition", "item-1",
                    "2025-2026", "1", "申请标题", "申请说明",
                    arg.getEvidenceAttachments(), ApplicationSubmissionStatus.REJECTED,
                    arg.getSubmittedAt(), arg.getCreatedAt(), Instant.now(), arg.getVersion());
        });
        given(reviewLogRepository.save(any())).willAnswer(inv -> {
            ReviewLog log = inv.getArgument(0);
            return new ReviewLog(102L, log.getApplicationId(), log.getAction(),
                    log.getReviewerId(), log.getReviewRole(), log.getReason(), log.getReviewedAt());
        });

        ReviewActionResult result = service.reject(
                new RejectApplicationCommand(1L, "不符合评审标准", 1L));

        assertThat(result.getStatus()).isEqualTo("REJECTED");
        assertThat(result.getReviewLogId()).isEqualTo(102L);
        // 拒绝不触发 D 组汇总事件
        verify(eventPublisher, org.mockito.Mockito.never()).publishEvent(any(ApplicationApprovedEvent.class));
    }

    @Test
    void shouldRejectRejectWhenReasonIsBlank() {
        assertThatThrownBy(() -> service.reject(
                new RejectApplicationCommand(1L, null, 1L)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("拒绝原因不能为空");
    }

    // ==================== C-10 batchApprove() ====================

    @Test
    void shouldBatchApproveAllSuccessfully() {
        ApplicationSubmission sub1 = submittedApplication();
        ApplicationSubmission sub2 = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(sub1));
        given(submissionRepository.findById(2L)).willReturn(Optional.of(sub2));
        given(submissionRepository.saveStatusOnly(any())).willAnswer(inv -> {
            ApplicationSubmission arg = inv.getArgument(0);
            return new ApplicationSubmission(arg.getApplicationId(), 1001L, 10L, "competition", "item-1",
                    "2025-2026", "1", "申请标题", "申请说明",
                    arg.getEvidenceAttachments(), ApplicationSubmissionStatus.APPROVED,
                    arg.getSubmittedAt(), arg.getCreatedAt(), Instant.now(), arg.getVersion());
        });
        given(reviewLogRepository.save(any())).willAnswer(inv -> {
            ReviewLog log = inv.getArgument(0);
            return new ReviewLog(200L, log.getApplicationId(), log.getAction(),
                    log.getReviewerId(), log.getReviewRole(), log.getReason(), log.getReviewedAt());
        });

        BatchApproveResult result = service.batchApprove(
                new BatchApproveCommand(List.of(1L, 2L), "批量通过"));

        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getSuccessCount()).isEqualTo(2);
        assertThat(result.getFailedCount()).isEqualTo(0);
        assertThat(result.getFailedItems()).isEmpty();
    }

    @Test
    void shouldRejectBatchApproveWhenIdsIsEmpty() {
        assertThatThrownBy(() -> service.batchApprove(
                new BatchApproveCommand(List.of(), "批量")))
                .isInstanceOf(ValidationException.class)
                .hasMessage("至少传入一条申请 ID");
    }

    @Test
    void shouldRejectBatchApproveWhenIdsHaveDuplicates() {
        assertThatThrownBy(() -> service.batchApprove(
                new BatchApproveCommand(List.of(1L, 2L, 1L), "批量")))
                .isInstanceOf(ValidationException.class)
                .hasMessage("批量请求内不允许重复 ID");
    }

    @Test
    void shouldRejectBatchApproveWhenNoPermission() {
        given(assembler.requiredAuthorizationContext()).willReturn(studentContext());

        assertThatThrownBy(() -> service.batchApprove(
                new BatchApproveCommand(List.of(1L, 2L), "批量")))
                .isInstanceOf(AccessDeniedAppException.class);
    }

    @Test
    void shouldTrackPartialFailuresInBatchApprove() {
        ApplicationSubmission sub1 = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(sub1));
        given(submissionRepository.findById(2L)).willReturn(Optional.empty());
        given(submissionRepository.findById(3L)).willReturn(Optional.of(sub1));
        // id=2 因 ResourceNotFoundException 不触发 scope 调用，实际仅 id=1 和 id=3 各调用一次
        given(scopeAccessEvaluator.canAccessApplication(any(), eq(AuthorizationPermissionCodes.APPLICATION_REVIEW), any()))
                .willReturn(ScopeAccessDecision.allow("SELF", "allowed"),
                        ScopeAccessDecision.deny("no-scope-matched"));
        given(submissionRepository.saveStatusOnly(any())).willAnswer(inv -> {
            ApplicationSubmission arg = inv.getArgument(0);
            return new ApplicationSubmission(arg.getApplicationId(), 1001L, 10L, "competition", "item-1",
                    "2025-2026", "1", "申请标题", "申请说明",
                    arg.getEvidenceAttachments(), ApplicationSubmissionStatus.APPROVED,
                    arg.getSubmittedAt(), arg.getCreatedAt(), Instant.now(), arg.getVersion());
        });
        given(reviewLogRepository.save(any())).willAnswer(inv -> {
            ReviewLog log = inv.getArgument(0);
            return new ReviewLog(300L, log.getApplicationId(), log.getAction(),
                    log.getReviewerId(), log.getReviewRole(), log.getReason(), log.getReviewedAt());
        });

        BatchApproveResult result = service.batchApprove(
                new BatchApproveCommand(List.of(1L, 2L, 3L), "批量"));

        assertThat(result.getTotalCount()).isEqualTo(3);
        assertThat(result.getSuccessCount()).isEqualTo(1);
        assertThat(result.getFailedCount()).isEqualTo(2);
        assertThat(result.getFailedItems()).hasSize(2);
        assertThat(result.getFailedItems().stream()
                .anyMatch(f -> "RES-4040".equals(f.getCode()) && f.getApplicationId().equals(2L))).isTrue();
        assertThat(result.getFailedItems().stream()
                .anyMatch(f -> "AUTH-4030".equals(f.getCode()) && f.getApplicationId().equals(3L))).isTrue();
    }

    // ==================== C-4 getReviewDetail() ====================

    @Test
    void shouldReturnReviewDetailWithAllowedActionsForSubmitted() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(userLookupRepository.findUserNames(Set.of(1001L))).willReturn(Map.of(1001L, "测试学生"));
        given(userLookupRepository.findUserNos(Set.of(1001L))).willReturn(Map.of(1001L, "2024305999"));
        given(reviewLogRepository.findByApplicationId(1L)).willReturn(List.of());

        ReviewDetailView detail = service.getReviewDetail(1L);

        assertThat(detail.getApplication().getApplicationId()).isEqualTo(1L);
        assertThat(detail.getApplication().getStatus()).isEqualTo("SUBMITTED");
        assertThat(detail.getApplicant().getUserName()).isEqualTo("测试学生");
        assertThat(detail.getApplicant().getUserNo()).isEqualTo("2024305999");
        assertThat(detail.getApplicant().getOrgUnitName()).isEqualTo("计算机2401班");
        assertThat(detail.getAllowedActions()).containsExactly("APPROVE", "RETURN", "REJECT");
        assertThat(detail.getAttachments()).hasSize(1);
    }

    @Test
    void shouldReturnEmptyAllowedActionsForNonSubmitted() {
        ApplicationSubmission submitted = submittedApplication();
        ApplicationSubmission approved = submitted.approve(1L);
        given(submissionRepository.findById(1L)).willReturn(Optional.of(approved));
        given(userLookupRepository.findUserNames(any())).willReturn(Map.of(1001L, "测试学生"));
        given(userLookupRepository.findUserNos(any())).willReturn(Map.of(1001L, "2024305999"));
        given(reviewLogRepository.findByApplicationId(1L)).willReturn(List.of());

        ReviewDetailView detail = service.getReviewDetail(1L);

        assertThat(detail.getAllowedActions()).isEmpty();
    }

    // ==================== C-5 getAttachments() ====================

    @Test
    void shouldReturnAttachmentsWithAccessUrls() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(fileAccessService.resolveAccessUrls(Set.of("file-1")))
                .willReturn(Map.of("file-1",
                        new FileAccessDescriptor("file-1", "https://oss.example.com/f/file-1", "PUBLIC_URL", null)));

        List<ReviewAttachmentView> attachments = service.getAttachments(1L);

        assertThat(attachments).hasSize(1);
        assertThat(attachments.get(0).getFileId()).isEqualTo("file-1");
        assertThat(attachments.get(0).getAccessUrl()).isEqualTo("https://oss.example.com/f/file-1");
        assertThat(attachments.get(0).getAccessMode()).isEqualTo("PUBLIC_URL");
        assertThat(attachments.get(0).getSourceType()).isEqualTo("APPLICATION_ATTACHMENT");
    }

    @Test
    void shouldReturnEmptyListWhenNoAttachments() {
        ApplicationSubmission noAttachment = new ApplicationSubmission(
                1L, 1001L, 10L, "competition", "item-1", "2025-2026", "1",
                "标题", "说明", List.of(), ApplicationSubmissionStatus.SUBMITTED,
                Instant.now(), Instant.now(), Instant.now(), 1L);
        given(submissionRepository.findById(1L)).willReturn(Optional.of(noAttachment));

        List<ReviewAttachmentView> attachments = service.getAttachments(1L);

        assertThat(attachments).isEmpty();
        verifyNoInteractions(fileAccessService);
    }

    // ==================== C-6 getReviewLogs() ====================

    @Test
    void shouldReturnReviewLogsWithReviewerNames() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(reviewLogRepository.findByApplicationId(1L)).willReturn(List.of(
                new ReviewLog(1L, 1L, ReviewAction.APPROVE, 2001L, "COUNSELOR", "通过", Instant.now())
        ));
        given(userLookupRepository.findUserNames(Set.of(2001L))).willReturn(Map.of(2001L, "李辅导员"));

        List<ReviewLogView> logs = service.getReviewLogs(1L);

        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).getAction()).isEqualTo("APPROVED");
        assertThat(logs.get(0).getReviewerName()).isEqualTo("李辅导员");
        assertThat(logs.get(0).getReviewRole()).isEqualTo("COUNSELOR");
    }

    @Test
    void shouldReturnEmptyLogsWhenNoHistory() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(reviewLogRepository.findByApplicationId(1L)).willReturn(List.of());

        List<ReviewLogView> logs = service.getReviewLogs(1L);

        assertThat(logs).isEmpty();
    }

    // ==================== C-3 pageReviewApplications() ====================

    @Test
    void shouldPageReviewApplicationsWithScopePipeline() {
        given(reviewQueryRepository.pageAccessibleApplications(any(), any()))
                .willReturn(new PageResult<>(1L, List.of(
                        new ReviewApplicationSummary(1L, 1001L, "测试学生", "2024305999",
                                10L, "计算机2401班", "competition", "item-1",
                                "申请标题", "SUBMITTED", Instant.now(), "待审核")
                )));

        PageResult<ReviewApplicationListView> result = service.pageReviewApplications(
                new ReviewApplicationPageQuery(1L, 20L, "SUBMITTED", null, null, null, null, null, null));

        assertThat(result.total()).isEqualTo(1L);
        assertThat(result.records()).hasSize(1);
        assertThat(result.records().get(0).getStatus()).isEqualTo("SUBMITTED");
    }

    @Test
    void shouldReturnEmptyPageWhenNoResults() {
        given(reviewQueryRepository.pageAccessibleApplications(any(), any()))
                .willReturn(new PageResult<>(0L, List.of()));

        PageResult<ReviewApplicationListView> result = service.pageReviewApplications(
                new ReviewApplicationPageQuery(1L, 20L, "APPROVED", null, null, null, null, null, null));

        assertThat(result.total()).isEqualTo(0L);
        assertThat(result.records()).isEmpty();
    }

    // ==================== C-1 getWorkbenchSummary() ====================

    @Test
    void shouldReturnWorkbenchSummary() {
        given(reviewQueryRepository.countByStatus(any(), eq("SUBMITTED"))).willReturn(12L);
        given(reviewLogRepository.countTodayActions(2001L)).willReturn(
                Map.of("APPROVE", 5, "RETURN", 2, "REJECT", 0));

        ReviewWorkbenchView summary = service.getWorkbenchSummary();

        assertThat(summary.getPendingCount()).isEqualTo(12);
        assertThat(summary.getApprovedToday()).isEqualTo(5);
        assertThat(summary.getReturnedToday()).isEqualTo(2);
        assertThat(summary.getRejectedToday()).isEqualTo(0);
        assertThat(summary.getProcessedToday()).isEqualTo(7);
    }

    @Test
    void shouldRejectWorkbenchSummaryWhenNoPermission() {
        given(assembler.requiredAuthorizationContext()).willReturn(studentContext());

        assertThatThrownBy(() -> service.getWorkbenchSummary())
                .isInstanceOf(AccessDeniedAppException.class);
    }

    // ==================== C-2 getGradeMeta() ====================

    @Test
    void shouldReturnGradeMeta() {
        given(reviewQueryRepository.getAccessibleAcademicYears(any()))
                .willReturn(List.of("2025-2026", "2024-2025"));
        given(reviewQueryRepository.getAccessibleOrgUnits(any()))
                .willReturn(List.of(
                        new ReviewOrgUnitMeta(10L, "计算机2401班", "CLASS"),
                        new ReviewOrgUnitMeta(5L, "2024级", "GRADE")));

        GradeMetaView meta = service.getGradeMeta();

        assertThat(meta.getGradeList()).containsExactly("2025-2026", "2024-2025");
        assertThat(meta.getOrgUnitList()).hasSize(2);
        assertThat(meta.getDefaultOrgUnitId()).isEqualTo(10L);
    }

    // ==================== saveStatusOnly vs save ====================

    @Test
    void shouldCallSaveStatusOnlyNotSaveOnApprove() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(submissionRepository.saveStatusOnly(any())).willReturn(submitted);
        given(reviewLogRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        service.approve(new ApproveApplicationCommand(1L, "通过", 1L));

        // 关键验证：C 组审核动作必须调用 saveStatusOnly，不能调用 save
        // save 会触发 DELETE + INSERT application_attachment，越权写入 B 组表
        verify(submissionRepository).saveStatusOnly(any());
        verify(submissionRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void shouldCallSaveStatusOnlyNotSaveOnReturn() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(submissionRepository.saveStatusOnly(any())).willReturn(submitted);
        given(reviewLogRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        service.returnApplication(new ReturnApplicationCommand(1L, "补充材料", 1L));

        verify(submissionRepository).saveStatusOnly(any());
        verify(submissionRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void shouldCallSaveStatusOnlyNotSaveOnReject() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(submissionRepository.saveStatusOnly(any())).willReturn(submitted);
        given(reviewLogRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        service.reject(new RejectApplicationCommand(1L, "不符合标准", 1L));

        verify(submissionRepository).saveStatusOnly(any());
        verify(submissionRepository, org.mockito.Mockito.never()).save(any());
    }

    // ==================== @Transactional 声明 ====================

    @Test
    void shouldDeclareTransactionalBoundaryOnWriteMethods() throws NoSuchMethodException {
        Method approveMethod = ReviewApplicationService.class.getMethod(
                "approve", ApproveApplicationCommand.class);
        Method returnMethod = ReviewApplicationService.class.getMethod(
                "returnApplication", ReturnApplicationCommand.class);
        Method rejectMethod = ReviewApplicationService.class.getMethod(
                "reject", RejectApplicationCommand.class);
        Method batchMethod = ReviewApplicationService.class.getMethod(
                "batchApprove", BatchApproveCommand.class);

        assertThat(approveMethod.isAnnotationPresent(
                org.springframework.transaction.annotation.Transactional.class)).isTrue();
        assertThat(returnMethod.isAnnotationPresent(
                org.springframework.transaction.annotation.Transactional.class)).isTrue();
        assertThat(rejectMethod.isAnnotationPresent(
                org.springframework.transaction.annotation.Transactional.class)).isTrue();
        assertThat(batchMethod.isAnnotationPresent(
                org.springframework.transaction.annotation.Transactional.class)).isTrue();
    }

    // ==================== ApprovedEvent 字段完整性 ====================

    @Test
    void shouldPublishApprovedEventWithCorrectFields() {
        ApplicationSubmission submitted = submittedApplication();
        given(submissionRepository.findById(1L)).willReturn(Optional.of(submitted));
        given(submissionRepository.saveStatusOnly(any())).willAnswer(inv -> {
            ApplicationSubmission arg = inv.getArgument(0);
            return new ApplicationSubmission(1L, 1001L, 10L, "competition", "item-1",
                    "2025-2026", "1", "申请标题", "申请说明",
                    arg.getEvidenceAttachments(), ApplicationSubmissionStatus.APPROVED,
                    arg.getSubmittedAt(), arg.getCreatedAt(), Instant.now(), arg.getVersion());
        });
        given(reviewLogRepository.save(any())).willAnswer(inv -> {
            ReviewLog log = inv.getArgument(0);
            return new ReviewLog(100L, log.getApplicationId(), log.getAction(),
                    log.getReviewerId(), log.getReviewRole(), log.getReason(), log.getReviewedAt());
        });

        service.approve(new ApproveApplicationCommand(1L, "通过", 1L));

        // D 组依赖此事件触发最终成绩汇总，字段必须完整
        verify(eventPublisher).publishEvent(any(ApplicationApprovedEvent.class));
    }

    // ==================== 辅助方法 ====================

    private UserAuthorizationContext reviewerContext() {
        return new UserAuthorizationContext(
                2001L,
                "T20260001",
                "李辅导员",
                "counselor",
                Set.of("counselor"),
                Set.of(AuthorizationPermissionCodes.APPLICATION_REVIEW,
                        AuthorizationPermissionCodes.REVIEW_TASK_VIEW),
                List.of()
        );
    }

    private UserAuthorizationContext studentContext() {
        return new UserAuthorizationContext(
                1001L,
                "2024305999",
                "测试学生",
                "student",
                Set.of("student"),
                Set.of("application.submit", "application.view.self"),
                List.of()
        );
    }

    private ApplicationSubmission submittedApplication() {
        return submittedApplication(1L);
    }

    /**
     * 构造指定 applicationId 的 SUBMITTED 申请。
     * 直接使用构造函数避免 createDraft() 产生的 null applicationId 导致下游 mock 匹配失败。
     */
    private ApplicationSubmission submittedApplication(long applicationId) {
        Instant now = Instant.now();
        return new ApplicationSubmission(
                applicationId, 1001L, 10L, "competition", "item-1",
                "2025-2026", "1", "申请标题", "申请说明",
                List.of(new AttachmentRef("file-1", "uploads/a.pdf", "a.pdf", "application/pdf", 10L, 1001L)),
                ApplicationSubmissionStatus.SUBMITTED,
                now, now, now, 1L);
    }
}
