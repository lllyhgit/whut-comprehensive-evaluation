package edu.whut.eval.app.review;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import edu.whut.eval.common.exception.AccessDeniedAppException;
import edu.whut.eval.common.exception.ConflictException;
import edu.whut.eval.common.exception.ResourceNotFoundException;
import edu.whut.eval.common.exception.ValidationException;
import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;
import edu.whut.eval.domain.shared.PageResult;
import edu.whut.eval.interfaces.exception.GlobalExceptionHandler;
import edu.whut.eval.interfaces.review.ReviewController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class ReviewControllerWebMvcTest {

    private ReviewApplicationService reviewApplicationService;
    private ObjectMapper objectMapper;
    private ReviewController controller;

    @BeforeEach
    void setUp() {
        reviewApplicationService = mock(ReviewApplicationService.class);
        objectMapper = new ObjectMapper();
        controller = new ReviewController(reviewApplicationService);
    }

    // ==================== C-7 POST /applications/{id}/approve ====================

    @Test
    void shouldApproveSuccessfully() throws Exception {
        given(reviewApplicationService.approve(any(ApproveApplicationCommand.class)))
                .willReturn(new ReviewActionResult(1L, "APPROVED", 2L, 100L, "2025-06-22 10:30:00"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/1/approve")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approvePayload())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.applicationId").value(1))
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.version").value(2))
                .andExpect(jsonPath("$.data.reviewLogId").value(100));
    }

    @Test
    void shouldReturn409WhenApproveConflict() throws Exception {
        given(reviewApplicationService.approve(any(ApproveApplicationCommand.class)))
                .willThrow(new ConflictException("仅允许审核已提交的申请"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/1/approve")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approvePayload())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("BIZ-4090"));
    }

    @Test
    void shouldReturn404WhenApplicationNotFound() throws Exception {
        given(reviewApplicationService.approve(any(ApproveApplicationCommand.class)))
                .willThrow(new ResourceNotFoundException("申请不存在"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/999/approve")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approvePayload())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("RES-4040"));
    }

    // ==================== C-8 POST /applications/{id}/return ====================

    @Test
    void shouldReturnApplicationSuccessfully() throws Exception {
        given(reviewApplicationService.returnApplication(any(ReturnApplicationCommand.class)))
                .willReturn(new ReviewActionResult(1L, "RETURNED", 2L, 101L, "2025-06-22 10:35:00"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/1/return")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(returnPayload())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RETURNED"))
                .andExpect(jsonPath("$.data.reviewLogId").value(101));
    }

    @Test
    void shouldReturn400WhenReturnReasonIsBlank() throws Exception {
        given(reviewApplicationService.returnApplication(any(ReturnApplicationCommand.class)))
                .willThrow(new ValidationException("退回原因不能为空"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/1/return")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(returnPayloadBlankReason())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VAL-4001"));
    }

    // ==================== C-9 POST /applications/{id}/reject ====================

    @Test
    void shouldRejectApplicationSuccessfully() throws Exception {
        given(reviewApplicationService.reject(any(RejectApplicationCommand.class)))
                .willReturn(new ReviewActionResult(1L, "REJECTED", 2L, 102L, "2025-06-22 10:40:00"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/1/reject")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rejectPayload())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"));
    }

    // ==================== C-10 POST /applications/batch-approve ====================

    @Test
    void shouldBatchApproveSuccessfully() throws Exception {
        given(reviewApplicationService.batchApprove(any(BatchApproveCommand.class)))
                .willReturn(new BatchApproveResult(3, 3, 0, List.of(), "2025-06-22 10:45:00"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/batch-approve")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batchApprovePayload())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(3))
                .andExpect(jsonPath("$.data.successCount").value(3))
                .andExpect(jsonPath("$.data.failedCount").value(0));
    }

    @Test
    void shouldReturn200WithPartialFailuresInBatch() throws Exception {
        BatchApproveResult partialResult = new BatchApproveResult(
                3, 1, 2,
                List.of(
                        new BatchApproveResult.FailedItem(2L, "RES-4040", "申请不存在"),
                        new BatchApproveResult.FailedItem(3L, "AUTH-4030", "无权限审批该申请")
                ),
                "2025-06-22 10:45:00"
        );
        given(reviewApplicationService.batchApprove(any(BatchApproveCommand.class)))
                .willReturn(partialResult);

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/batch-approve")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batchApprovePayload())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(3))
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failedCount").value(2))
                .andExpect(jsonPath("$.data.failedItems[0].code").value("RES-4040"));
    }

    @Test
    void shouldReturn403WhenBatchApproveNoPermission() throws Exception {
        given(reviewApplicationService.batchApprove(any(BatchApproveCommand.class)))
                .willThrow(new AccessDeniedAppException("当前用户无审核权限"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(post("/api/review/applications/batch-approve")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(batchApprovePayload())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH-4030"));
    }

    // ==================== C-1 GET /tasks/summary ====================

    @Test
    void shouldReturnWorkbenchSummary() throws Exception {
        given(reviewApplicationService.getWorkbenchSummary())
                .willReturn(new ReviewWorkbenchView(12, 5, 2, 0, 7));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/tasks/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingCount").value(12))
                .andExpect(jsonPath("$.data.approvedToday").value(5))
                .andExpect(jsonPath("$.data.processedToday").value(7));
    }

    // ==================== C-2 GET /meta/grades ====================

    @Test
    void shouldReturnGradeMeta() throws Exception {
        given(reviewApplicationService.getGradeMeta())
                .willReturn(new GradeMetaView(
                        List.of("2025-2026", "2024-2025"),
                        List.of(new GradeMetaView.OrgUnitMeta(10L, "计算机2401班", "CLASS")),
                        10L));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/meta/grades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gradeList[0]").value("2025-2026"))
                .andExpect(jsonPath("$.data.orgUnitList[0].orgUnitId").value(10))
                .andExpect(jsonPath("$.data.defaultOrgUnitId").value(10));
    }

    // ==================== C-3 GET /applications ====================

    @Test
    void shouldPageReviewApplications() throws Exception {
        given(reviewApplicationService.pageReviewApplications(any(ReviewApplicationPageQuery.class)))
                .willReturn(new PageResult<>(1L, List.of(
                        new ReviewApplicationListView(
                                1L, 1001L, "测试学生", "2024305999", 10L, "计算机2401班",
                                "competition", "item-1", "申请标题", "SUBMITTED",
                                "2025-06-22 09:00:00", "待审核")
                )));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/applications")
                        .param("pageNo", "1")
                        .param("pageSize", "20")
                        .param("status", "SUBMITTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].status").value("SUBMITTED"));
    }

    @Test
    void shouldReturnEmptyPageWhenNoResults() throws Exception {
        given(reviewApplicationService.pageReviewApplications(any(ReviewApplicationPageQuery.class)))
                .willReturn(new PageResult<>(0L, List.of()));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.records").isEmpty());
    }

    // ==================== C-4 GET /applications/{id} ====================

    @Test
    void shouldReturnReviewDetail() throws Exception {
        ReviewDetailView.ApplicationInfo appInfo = new ReviewDetailView.ApplicationInfo(
                1L, "申请标题", "申请说明", "competition", "item-1",
                "2025-2026", "1", "SUBMITTED", 1L,
                "2025-06-22 09:00:00", "2025-06-22 08:00:00", "2025-06-22 09:00:00");
        ReviewDetailView.ApplicantInfo applicantInfo = new ReviewDetailView.ApplicantInfo(
                1001L, "测试学生", "2024305999", 10L, "计算机2401班");
        ReviewDetailView detail = new ReviewDetailView(
                appInfo, applicantInfo, List.of(), List.of(),
                List.of("APPROVE", "RETURN", "REJECT"));
        given(reviewApplicationService.getReviewDetail(1L)).willReturn(detail);

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/applications/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.application.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.applicant.userName").value("测试学生"))
                .andExpect(jsonPath("$.data.allowedActions[0]").value("APPROVE"));
    }

    // ==================== C-5 GET /applications/{id}/attachments ====================

    @Test
    void shouldReturnAttachments() throws Exception {
        given(reviewApplicationService.getAttachments(1L))
                .willReturn(List.of(
                        new ReviewAttachmentView("file-1", "证书.pdf", "application/pdf",
                                102400L, "APPLICATION_ATTACHMENT",
                                "https://oss.example.com/files/file-1", "PUBLIC_URL", null)
                ));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/applications/1/attachments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].fileId").value("file-1"))
                .andExpect(jsonPath("$.data[0].sourceType").value("APPLICATION_ATTACHMENT"));
    }

    // ==================== C-6 GET /applications/{id}/logs ====================

    @Test
    void shouldReturnReviewLogs() throws Exception {
        given(reviewApplicationService.getReviewLogs(1L))
                .willReturn(List.of(
                        new ReviewLogView(1L, "APPROVED", 2001L, "李辅导员",
                                "COUNSELOR", "材料完整", "2025-06-22 10:30:00")
                ));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/applications/1/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].action").value("APPROVED"))
                .andExpect(jsonPath("$.data[0].reviewerName").value("李辅导员"));
    }

    @Test
    void shouldReturnEmptyLogsWhenNoHistory() throws Exception {
        given(reviewApplicationService.getReviewLogs(1L)).willReturn(List.of());

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/applications/1/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    // ==================== 跨接口 403 ====================

    @Test
    void shouldReturn403WhenAccessDeniedOnDetail() throws Exception {
        given(reviewApplicationService.getReviewDetail(1L))
                .willThrow(new AccessDeniedAppException("当前审核人无权限访问该申请"));

        standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build()
                .perform(get("/api/review/applications/1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH-4030"));
    }

    // ==================== 辅助方法 ====================

    private ApprovePayload approvePayload() {
        return new ApprovePayload("材料完整，予以通过", 1L);
    }

    private ReturnPayload returnPayload() {
        return new ReturnPayload("附件不足，请补充", 1L);
    }

    private ReturnPayload returnPayloadBlankReason() {
        return new ReturnPayload("", 1L);
    }

    private RejectPayload rejectPayload() {
        return new RejectPayload("不符合评审标准", 1L);
    }

    private BatchApprovePayload batchApprovePayload() {
        return new BatchApprovePayload(List.of(1L, 2L, 3L), "批量通过");
    }

    private record ApprovePayload(String comment, Long expectedVersion) {}
    private record ReturnPayload(String reason, Long expectedVersion) {}
    private record RejectPayload(String reason, Long expectedVersion) {}
    private record BatchApprovePayload(List<Long> applicationIds, String comment) {}
}
