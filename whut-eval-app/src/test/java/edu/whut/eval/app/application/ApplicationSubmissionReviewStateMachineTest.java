package edu.whut.eval.app.application;

import edu.whut.eval.common.exception.ConflictException;
import edu.whut.eval.domain.application.model.ApplicationSubmission;
import edu.whut.eval.domain.application.model.ApplicationSubmissionStatus;
import edu.whut.eval.domain.application.model.AttachmentRef;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * C 组审核状态机测试。
 * 验证 ApplicationSubmission 聚合上 approve / returnForRevision / reject 三个审核动作
 * 的状态转换、守卫规则和乐观锁版本控制。
 */
class ApplicationSubmissionReviewStateMachineTest {

    // ==================== approve() ====================

    @Test
    void shouldApproveFromSubmitted() {
        ApplicationSubmission submitted = submittedApplication();

        ApplicationSubmission approved = submitted.approve(submitted.getVersion());

        assertThat(approved.getStatus()).isEqualTo(ApplicationSubmissionStatus.APPROVED);
        assertThat(approved.getVersion()).isEqualTo(submitted.getVersion() + 1);
        assertThat(approved.getApplicationId()).isEqualTo(submitted.getApplicationId());
        assertThat(approved.getApplicantUserId()).isEqualTo(submitted.getApplicantUserId());
        // 附件快照在审批后应保持不变
        assertThat(approved.getEvidenceAttachments()).hasSize(1);
    }

    @Test
    void shouldReturnForRevisionFromSubmitted() {
        ApplicationSubmission submitted = submittedApplication();

        ApplicationSubmission returned = submitted.returnForRevision(submitted.getVersion());

        assertThat(returned.getStatus()).isEqualTo(ApplicationSubmissionStatus.RETURNED);
        assertThat(returned.getVersion()).isEqualTo(submitted.getVersion() + 1);
        assertThat(returned.getEvidenceAttachments()).hasSize(1);
    }

    @Test
    void shouldRejectFromSubmitted() {
        ApplicationSubmission submitted = submittedApplication();

        ApplicationSubmission rejected = submitted.reject(submitted.getVersion());

        assertThat(rejected.getStatus()).isEqualTo(ApplicationSubmissionStatus.REJECTED);
        assertThat(rejected.getVersion()).isEqualTo(submitted.getVersion() + 1);
    }

    // ==================== 守卫：非 SUBMITTED 状态不允许审核 ====================

    @Test
    void shouldRejectApproveWhenNotSubmitted() {
        ApplicationSubmission draft = draftApplication();
        ApplicationSubmission returned = draft.submit(0L).returnForRevision(1L);
        ApplicationSubmission approved = draft.submit(0L).approve(1L);
        ApplicationSubmission rejected = draft.submit(0L).reject(1L);
        // WITHDRAWN 由 B 组 withdraw() 生成；直接构造终态用于审核守卫测试
        ApplicationSubmission withdrawn = new ApplicationSubmission(
                1L, 1001L, 10L, "competition", "item-1", "2025-2026", "1",
                "申请标题", "申请说明", approved.getEvidenceAttachments(),
                ApplicationSubmissionStatus.WITHDRAWN,
                approved.getSubmittedAt(), approved.getCreatedAt(), Instant.now(), 5L);

        assertThatThrownBy(() -> draft.approve(0L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("仅允许审核已提交的申请");
        assertThatThrownBy(() -> returned.approve(returned.getVersion()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("仅允许审核已提交的申请");
        assertThatThrownBy(() -> approved.approve(approved.getVersion()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("仅允许审核已提交的申请");
        assertThatThrownBy(() -> rejected.approve(rejected.getVersion()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("仅允许审核已提交的申请");
        assertThatThrownBy(() -> withdrawn.approve(withdrawn.getVersion()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("仅允许审核已提交的申请");
    }

    @Test
    void shouldRejectReturnWhenNotSubmitted() {
        ApplicationSubmission draft = draftApplication();

        assertThatThrownBy(() -> draft.returnForRevision(0L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("仅允许审核已提交的申请");
    }

    @Test
    void shouldRejectRejectWhenNotSubmitted() {
        ApplicationSubmission draft = draftApplication();

        assertThatThrownBy(() -> draft.reject(0L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("仅允许审核已提交的申请");
    }

    // ==================== 乐观锁版本校验 ====================

    @Test
    void shouldRejectApproveWhenVersionMismatch() {
        ApplicationSubmission submitted = submittedApplication();

        assertThatThrownBy(() -> submitted.approve(submitted.getVersion() + 1))
                .isInstanceOf(ConflictException.class)
                .hasMessage("申请版本已变更，请刷新后重试");
    }

    @Test
    void shouldRejectReturnWhenVersionMismatch() {
        ApplicationSubmission submitted = submittedApplication();

        assertThatThrownBy(() -> submitted.returnForRevision(submitted.getVersion() - 1))
                .isInstanceOf(ConflictException.class)
                .hasMessage("申请版本已变更，请刷新后重试");
    }

    @Test
    void shouldRejectRejectWhenVersionMismatch() {
        ApplicationSubmission submitted = submittedApplication();

        assertThatThrownBy(() -> submitted.reject(999L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("申请版本已变更，请刷新后重试");
    }

    // ==================== 状态机连续性 ====================

    @Test
    void shouldAllowResubmitAfterReturned() {
        ApplicationSubmission submitted = submittedApplication();
        ApplicationSubmission returned = submitted.returnForRevision(submitted.getVersion());

        // B 组语义：RETURNED 后学生可再次提交，提交后的申请应可被再次审核
        ApplicationSubmission resubmitted = returned.submit(returned.getVersion());

        assertThat(resubmitted.getStatus()).isEqualTo(ApplicationSubmissionStatus.SUBMITTED);
        ApplicationSubmission approved = resubmitted.approve(resubmitted.getVersion());
        assertThat(approved.getStatus()).isEqualTo(ApplicationSubmissionStatus.APPROVED);
    }

    // ==================== ReviewAction 与状态对应 ====================

    @Test
    void shouldProduceCorrectStatusForEachReviewAction() {
        ApplicationSubmission submitted = submittedApplication();
        long v = submitted.getVersion();

        assertThat(submitted.approve(v).getStatus()).isEqualTo(ApplicationSubmissionStatus.APPROVED);
        assertThat(submitted.returnForRevision(v).getStatus()).isEqualTo(ApplicationSubmissionStatus.RETURNED);
        assertThat(submitted.reject(v).getStatus()).isEqualTo(ApplicationSubmissionStatus.REJECTED);
    }

    // ==================== 终态不可被再次审核 ====================

    @Test
    void shouldNotAllowReviewOnTerminalStates() {
        ApplicationSubmission submitted = submittedApplication();
        long v = submitted.getVersion();

        ApplicationSubmission approved = submitted.approve(v);
        ApplicationSubmission rejected = submitted.reject(v);

        // APPROVED 和 REJECTED 都是终态，不可再审核
        assertThat(approved.getStatus().reviewable()).isFalse();
        assertThat(rejected.getStatus().reviewable()).isFalse();
    }

    // ==================== 辅助方法 ====================

    private ApplicationSubmission submittedApplication() {
        return ApplicationSubmission.createDraft(
                1001L,
                10L,
                "competition",
                "item-1",
                "2025-2026",
                "1",
                "申请标题",
                "申请说明",
                List.of(new AttachmentRef("file-1", "uploads/a.pdf", "a.pdf", "application/pdf", 10L, 1001L))
        ).submit(0L);
    }

    private ApplicationSubmission draftApplication() {
        return ApplicationSubmission.createDraft(
                1001L,
                10L,
                "competition",
                "item-1",
                "2025-2026",
                "1",
                "申请标题",
                "申请说明",
                List.of(new AttachmentRef("file-1", "uploads/a.pdf", "a.pdf", "application/pdf", 10L, 1001L))
        );
    }
}
