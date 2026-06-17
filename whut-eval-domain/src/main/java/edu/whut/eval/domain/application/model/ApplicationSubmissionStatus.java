package edu.whut.eval.domain.application.model;

/**
 * 申请提交状态。
 */
public enum ApplicationSubmissionStatus {
    DRAFT,
    SUBMITTED,
    RETURNED,
    APPROVED,
    REJECTED,
    WITHDRAWN;

    /**
     * 当前状态是否允许学生继续编辑。
     */
    public boolean editableByStudent() {
        return this == DRAFT || this == RETURNED;
    }

    /**
     * 当前状态是否允许审核动作（通过/退回/拒绝）。
     */
    public boolean reviewable() {
        return this == SUBMITTED;
    }
}
