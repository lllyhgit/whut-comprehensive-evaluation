package edu.whut.eval.app.review;

import edu.whut.eval.application.auth.AuthorizationPermissionCodes;
import edu.whut.eval.interfaces.review.ReviewController;
import edu.whut.eval.interfaces.review.request.ApproveRequest;
import edu.whut.eval.interfaces.review.request.BatchApproveRequest;
import edu.whut.eval.interfaces.review.request.RejectRequest;
import edu.whut.eval.interfaces.review.request.ReturnRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * C 组审核 Controller 安全注解测试。
 * 验证所有 10 个端点方法均声明了正确的 @PreAuthorize 权限码常量引用。
 */
class ReviewControllerSecurityAnnotationTest {

    // ==================== C-1 工作台摘要 ====================

    @Test
    void shouldRequireReviewTaskViewOnGetWorkbenchSummary() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod("getWorkbenchSummary");

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).REVIEW_TASK_VIEW)");
        assertThat(AuthorizationPermissionCodes.REVIEW_TASK_VIEW).isEqualTo("review.task.view");
    }

    // ==================== C-2 年级/组织元数据 ====================

    @Test
    void shouldRequireReviewTaskViewOnGetGradeMeta() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod("getGradeMeta");

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).REVIEW_TASK_VIEW)");
    }

    // ==================== C-3 审核列表分页查询 ====================

    @Test
    void shouldRequireApplicationReviewOnGetApplications() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod(
                "getApplications",
                long.class, long.class,
                String.class, String.class, String.class,
                String.class, String.class, String.class, Long.class
        );

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
        assertThat(AuthorizationPermissionCodes.APPLICATION_REVIEW).isEqualTo("application.review");
    }

    // ==================== C-4 审核详情 ====================

    @Test
    void shouldRequireApplicationReviewOnGetDetail() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod("getDetail", Long.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
    }

    // ==================== C-5 附件查看 ====================

    @Test
    void shouldRequireApplicationReviewOnGetAttachments() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod("getAttachments", Long.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
    }

    // ==================== C-6 审核轨迹 ====================

    @Test
    void shouldRequireApplicationReviewOnGetReviewLogs() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod("getReviewLogs", Long.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
    }

    // ==================== C-7 审批通过 ====================

    @Test
    void shouldRequireApplicationReviewOnApprove() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod(
                "approve", Long.class, ApproveRequest.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
    }

    // ==================== C-8 退回补充 ====================

    @Test
    void shouldRequireApplicationReviewOnReturnApplication() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod(
                "returnApplication", Long.class, ReturnRequest.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
    }

    // ==================== C-9 审批拒绝 ====================

    @Test
    void shouldRequireApplicationReviewOnReject() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod(
                "reject", Long.class, RejectRequest.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
    }

    // ==================== C-10 批量审批通过 ====================

    @Test
    void shouldRequireApplicationReviewOnBatchApprove() throws NoSuchMethodException {
        Method method = ReviewController.class.getMethod(
                "batchApprove", BatchApproveRequest.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).isEqualTo(
                "hasAuthority(T(edu.whut.eval.application.auth.AuthorizationPermissionCodes).APPLICATION_REVIEW)");
    }

    // ==================== 权限码常量一致性 ====================

    @Test
    void shouldPermissionCodeConstantsBeConsistent() {
        assertThat(AuthorizationPermissionCodes.APPLICATION_REVIEW).isEqualTo("application.review");
        assertThat(AuthorizationPermissionCodes.REVIEW_TASK_VIEW).isEqualTo("review.task.view");
    }
}
