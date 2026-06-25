package edu.whut.eval.interfaces.review;

import edu.whut.eval.application.review.command.ApproveApplicationCommand;
import edu.whut.eval.application.review.command.BatchApproveCommand;
import edu.whut.eval.application.review.command.RejectApplicationCommand;
import edu.whut.eval.application.review.command.ReturnApplicationCommand;
import edu.whut.eval.application.review.query.BatchApproveResult;
import edu.whut.eval.application.review.query.GradeMetaView;
import edu.whut.eval.application.review.query.ReviewApplicationListView;
import edu.whut.eval.application.review.query.ReviewActionResult;
import edu.whut.eval.application.review.query.ReviewAttachmentView;
import edu.whut.eval.application.review.query.ReviewDetailView;
import edu.whut.eval.application.review.query.ReviewLogView;
import edu.whut.eval.application.review.query.ReviewWorkbenchView;
import edu.whut.eval.application.review.service.ReviewApplicationService;
import edu.whut.eval.common.api.ApiResponse;
import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;
import edu.whut.eval.domain.shared.PageResult;
import edu.whut.eval.interfaces.review.request.ApproveRequest;
import edu.whut.eval.interfaces.review.request.BatchApproveRequest;
import edu.whut.eval.interfaces.review.request.RejectRequest;
import edu.whut.eval.interfaces.review.request.ReturnRequest;
import edu.whut.eval.interfaces.review.response.BatchApproveResponse;
import edu.whut.eval.interfaces.review.response.GradeMetaResponse;
import edu.whut.eval.interfaces.review.response.ReviewActionResponse;
import edu.whut.eval.interfaces.review.response.ReviewApplicationListResponse;
import edu.whut.eval.interfaces.review.response.ReviewAttachmentResponse;
import edu.whut.eval.interfaces.review.response.ReviewDetailResponse;
import edu.whut.eval.interfaces.review.response.ReviewLogResponse;
import edu.whut.eval.interfaces.review.response.ReviewWorkbenchResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 审核 Controller，负责审核工作流全部接口。
 */
@RestController
@Validated
@RequestMapping("/api/review")
public class ReviewController {

    private final ReviewApplicationService reviewApplicationService;

    public ReviewController(ReviewApplicationService reviewApplicationService) {
        this.reviewApplicationService = reviewApplicationService;
    }

    /**
     * C-1 审核工作台摘要。
     * 返回当前审核人待审数和今日各动作统计。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).REVIEW_TASK_VIEW)")
    @GetMapping("/tasks/summary")
    public ApiResponse<ReviewWorkbenchResponse> getWorkbenchSummary() {
        ReviewWorkbenchView view = reviewApplicationService.getWorkbenchSummary();
        return ApiResponse.success(toWorkbenchResponse(view));
    }

    /**
     * C-2 获取可选年级/组织过滤条件。
     * 返回授权范围内的年级列表和组织单元列表。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).REVIEW_TASK_VIEW)")
    @GetMapping("/meta/grades")
    public ApiResponse<GradeMetaResponse> getGradeMeta() {
        GradeMetaView view = reviewApplicationService.getGradeMeta();
        return ApiResponse.success(toGradeMetaResponse(view));
    }

    /**
     * C-10 批量审批通过。
     * 逐条处理，单条失败不中断整批。整批固定返回 200。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @PostMapping("/applications/batch-approve")
    public ApiResponse<BatchApproveResponse> batchApprove(@Valid @RequestBody BatchApproveRequest request) {
        BatchApproveResult result = reviewApplicationService.batchApprove(
                new BatchApproveCommand(request.getApplicationIds(), request.getComment())
        );
        return ApiResponse.success(toBatchResponse(result));
    }

    /**
     * C-7 审批通过。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @PostMapping("/applications/{applicationId}/approve")
    public ApiResponse<ReviewActionResponse> approve(@PathVariable Long applicationId,
                                                      @Valid @RequestBody ApproveRequest request) {
        ReviewActionResult result = reviewApplicationService.approve(
                new ApproveApplicationCommand(applicationId, request.getComment(), request.getExpectedVersion())
        );
        return ApiResponse.success(toResponse(result));
    }

    /**
     * C-8 退回补充。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @PostMapping("/applications/{applicationId}/return")
    public ApiResponse<ReviewActionResponse> returnApplication(@PathVariable Long applicationId,
                                                                @Valid @RequestBody ReturnRequest request) {
        ReviewActionResult result = reviewApplicationService.returnApplication(
                new ReturnApplicationCommand(applicationId, request.getReason(), request.getExpectedVersion())
        );
        return ApiResponse.success(toResponse(result));
    }

    /**
     * C-9 审批拒绝。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @PostMapping("/applications/{applicationId}/reject")
    public ApiResponse<ReviewActionResponse> reject(@PathVariable Long applicationId,
                                                     @Valid @RequestBody RejectRequest request) {
        ReviewActionResult result = reviewApplicationService.reject(
                new RejectApplicationCommand(applicationId, request.getReason(), request.getExpectedVersion())
        );
        return ApiResponse.success(toResponse(result));
    }

    /**
     * C-6 查询审核轨迹。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @GetMapping("/applications/{applicationId}/logs")
    public ApiResponse<List<ReviewLogResponse>> getReviewLogs(@PathVariable Long applicationId) {
        List<ReviewLogView> views = reviewApplicationService.getReviewLogs(applicationId);
        List<ReviewLogResponse> responseList = views.stream()
                .map(this::toLogResponse)
                .toList();
        return ApiResponse.success(responseList);
    }

    /**
     * C-4 审核详情。
     * 返回申请主体、申请人信息、附件列表、审核轨迹和可执行动作。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @GetMapping("/applications/{applicationId}")
    public ApiResponse<ReviewDetailResponse> getDetail(@PathVariable Long applicationId) {
        ReviewDetailView view = reviewApplicationService.getReviewDetail(applicationId);
        return ApiResponse.success(toDetailResponse(view));
    }

    /**
     * C-5 附件查看。
     * 返回申请附件的元信息与访问 URL。附件列表从申请聚合获取，不信任前端传参。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @GetMapping("/applications/{applicationId}/attachments")
    public ApiResponse<List<ReviewAttachmentResponse>> getAttachments(@PathVariable Long applicationId) {
        List<ReviewAttachmentView> views = reviewApplicationService.getAttachments(applicationId);
        List<ReviewAttachmentResponse> responseList = views.stream()
                .map(this::toAttachmentResponse)
                .toList();
        return ApiResponse.success(responseList);
    }

    /**
     * C-3 分页查询待审/已审申请。
     * 查询结果由 A 组范围管线自动过滤，审核人只能看到自己管辖范围内的申请。
     */
    @PreAuthorize("hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)")
    @GetMapping("/applications")
    public ApiResponse<PageResult<ReviewApplicationListResponse>> getApplications(
            @RequestParam(defaultValue = "1") @Min(1) long pageNo,
            @RequestParam(defaultValue = "20") @Min(1) long pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String term,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) String itemCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long orgUnitId) {
        ReviewApplicationPageQuery query = new ReviewApplicationPageQuery(
                pageNo, pageSize, status, academicYear, term, categoryCode, itemCode, keyword, orgUnitId);
        PageResult<ReviewApplicationListView> result = reviewApplicationService.pageReviewApplications(query);

        List<ReviewApplicationListResponse> responseList = result.records().stream()
                .map(this::toApplicationListResponse)
                .toList();
        return ApiResponse.success(new PageResult<>(result.total(), responseList));
    }

    private ReviewApplicationListResponse toApplicationListResponse(ReviewApplicationListView view) {
        ReviewApplicationListResponse response = new ReviewApplicationListResponse();
        response.setApplicationId(view.getApplicationId());
        response.setApplicantUserId(view.getApplicantUserId());
        response.setApplicantUserName(view.getApplicantUserName());
        response.setApplicantUserNo(view.getApplicantUserNo());
        response.setOrgUnitName(view.getOrgUnitName());
        response.setCategoryCode(view.getCategoryCode());
        response.setItemCode(view.getItemCode());
        response.setTitle(view.getTitle());
        response.setStatus(view.getStatus());
        response.setSubmittedAt(view.getSubmittedAt());
        response.setCurrentReviewNode(view.getCurrentReviewNode());
        return response;
    }

    private ReviewAttachmentResponse toAttachmentResponse(ReviewAttachmentView view) {
        ReviewAttachmentResponse response = new ReviewAttachmentResponse();
        response.setFileId(view.getFileId());
        response.setOriginalFilename(view.getOriginalFilename());
        response.setContentType(view.getContentType());
        response.setSize(view.getSize());
        response.setSourceType(view.getSourceType());
        response.setAccessUrl(view.getAccessUrl());
        response.setAccessMode(view.getAccessMode());
        response.setExpiresAt(view.getExpiresAt());
        return response;
    }

    private ReviewDetailResponse toDetailResponse(ReviewDetailView view) {
        ReviewDetailResponse response = new ReviewDetailResponse();

        ReviewDetailView.ApplicationInfo app = view.getApplication();
        ReviewDetailResponse.ApplicationInfo appInfo = new ReviewDetailResponse.ApplicationInfo();
        appInfo.setApplicationId(app.getApplicationId());
        appInfo.setTitle(app.getTitle());
        appInfo.setDescription(app.getDescription());
        appInfo.setCategoryCode(app.getCategoryCode());
        appInfo.setItemCode(app.getItemCode());
        appInfo.setAcademicYear(app.getAcademicYear());
        appInfo.setTerm(app.getTerm());
        appInfo.setStatus(app.getStatus());
        appInfo.setVersion(app.getVersion());
        appInfo.setSubmittedAt(app.getSubmittedAt());
        appInfo.setCreatedAt(app.getCreatedAt());
        appInfo.setUpdatedAt(app.getUpdatedAt());
        response.setApplication(appInfo);

        ReviewDetailView.ApplicantInfo applicant = view.getApplicant();
        ReviewDetailResponse.ApplicantInfo applicantInfo = new ReviewDetailResponse.ApplicantInfo();
        applicantInfo.setUserId(applicant.getUserId());
        applicantInfo.setUserName(applicant.getUserName());
        applicantInfo.setUserNo(applicant.getUserNo());
        applicantInfo.setOrgUnitId(applicant.getOrgUnitId());
        applicantInfo.setOrgUnitName(applicant.getOrgUnitName());
        response.setApplicant(applicantInfo);

        List<ReviewDetailResponse.AttachmentInfo> attachmentInfos = view.getAttachments().stream()
                .map(att -> {
                    ReviewDetailResponse.AttachmentInfo info = new ReviewDetailResponse.AttachmentInfo();
                    info.setFileId(att.getFileId());
                    info.setOriginalFilename(att.getOriginalFilename());
                    info.setContentType(att.getContentType());
                    info.setSize(att.getSize());
                    info.setSourceType(att.getSourceType());
                    return info;
                })
                .toList();
        response.setAttachments(attachmentInfos);

        List<ReviewLogResponse> logResponses = view.getReviewLogs().stream()
                .map(log -> {
                    ReviewLogResponse logResp = new ReviewLogResponse();
                    logResp.setReviewLogId(log.getReviewLogId());
                    logResp.setAction(log.getAction());
                    logResp.setReviewerId(log.getReviewerId());
                    logResp.setReviewerName(log.getReviewerName());
                    logResp.setReviewRole(log.getReviewRole());
                    logResp.setReason(log.getReason());
                    logResp.setReviewedAt(log.getReviewedAt());
                    return logResp;
                })
                .toList();
        response.setReviewLogs(logResponses);

        response.setAllowedActions(view.getAllowedActions());
        return response;
    }

    private ReviewActionResponse toResponse(ReviewActionResult result) {
        ReviewActionResponse response = new ReviewActionResponse();
        response.setApplicationId(result.getApplicationId());
        response.setStatus(result.getStatus());
        response.setVersion(result.getVersion());
        response.setReviewLogId(result.getReviewLogId());
        response.setReviewedAt(result.getReviewedAt());
        return response;
    }

    private BatchApproveResponse toBatchResponse(BatchApproveResult result) {
        BatchApproveResponse response = new BatchApproveResponse();
        response.setTotalCount(result.getTotalCount());
        response.setSuccessCount(result.getSuccessCount());
        response.setFailedCount(result.getFailedCount());
        response.setFailedItems(result.getFailedItems().stream()
                .map(fi -> {
                    BatchApproveResponse.FailedItem item = new BatchApproveResponse.FailedItem();
                    item.setApplicationId(fi.getApplicationId());
                    item.setCode(fi.getCode());
                    item.setMessage(fi.getMessage());
                    return item;
                })
                .toList());
        response.setProcessedAt(result.getProcessedAt());
        return response;
    }

    private ReviewWorkbenchResponse toWorkbenchResponse(ReviewWorkbenchView view) {
        ReviewWorkbenchResponse response = new ReviewWorkbenchResponse();
        response.setPendingCount(view.getPendingCount());
        response.setApprovedToday(view.getApprovedToday());
        response.setReturnedToday(view.getReturnedToday());
        response.setRejectedToday(view.getRejectedToday());
        response.setProcessedToday(view.getProcessedToday());
        return response;
    }

    private GradeMetaResponse toGradeMetaResponse(GradeMetaView view) {
        GradeMetaResponse response = new GradeMetaResponse();
        response.setGradeList(view.getGradeList());
        response.setOrgUnitList(view.getOrgUnitList().stream()
                .map(org -> {
                    GradeMetaResponse.OrgUnitMeta meta = new GradeMetaResponse.OrgUnitMeta();
                    meta.setOrgUnitId(org.getOrgUnitId());
                    meta.setOrgUnitName(org.getOrgUnitName());
                    meta.setOrgUnitType(org.getOrgUnitType());
                    return meta;
                })
                .toList());
        response.setDefaultOrgUnitId(view.getDefaultOrgUnitId());
        return response;
    }

    private ReviewLogResponse toLogResponse(ReviewLogView view) {
        ReviewLogResponse response = new ReviewLogResponse();
        response.setReviewLogId(view.getReviewLogId());
        response.setAction(view.getAction());
        response.setReviewerId(view.getReviewerId());
        response.setReviewerName(view.getReviewerName());
        response.setReviewRole(view.getReviewRole());
        response.setReason(view.getReason());
        response.setReviewedAt(view.getReviewedAt());
        return response;
    }
}
