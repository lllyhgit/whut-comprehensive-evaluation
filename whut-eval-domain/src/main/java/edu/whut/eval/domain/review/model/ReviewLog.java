package edu.whut.eval.domain.review.model;

import java.time.Instant;

/**
 * 审核轨迹领域记录。
 */
public class ReviewLog {

    private final Long reviewLogId;
    private final Long applicationId;
    private final ReviewAction action;
    private final Long reviewerId;
    private final String reviewRole;
    private final String reason;
    private final Instant reviewedAt;

    public ReviewLog(Long reviewLogId,
                     Long applicationId,
                     ReviewAction action,
                     Long reviewerId,
                     String reviewRole,
                     String reason,
                     Instant reviewedAt) {
        this.reviewLogId = reviewLogId;
        this.applicationId = applicationId;
        this.action = action;
        this.reviewerId = reviewerId;
        this.reviewRole = reviewRole;
        this.reason = reason;
        this.reviewedAt = reviewedAt;
    }

    public Long getReviewLogId() {
        return reviewLogId;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public ReviewAction getAction() {
        return action;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public String getReviewRole() {
        return reviewRole;
    }

    public String getReason() {
        return reason;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
