package edu.whut.eval.application.review.query;

/**
 * 审核轨迹视图。
 */
public class ReviewLogView {

    private final Long reviewLogId;
    private final String action;
    private final Long reviewerId;
    private final String reviewerName;
    private final String reviewRole;
    private final String reason;
    private final String reviewedAt;

    public ReviewLogView(Long reviewLogId,
                         String action,
                         Long reviewerId,
                         String reviewerName,
                         String reviewRole,
                         String reason,
                         String reviewedAt) {
        this.reviewLogId = reviewLogId;
        this.action = action;
        this.reviewerId = reviewerId;
        this.reviewerName = reviewerName;
        this.reviewRole = reviewRole;
        this.reason = reason;
        this.reviewedAt = reviewedAt;
    }

    public Long getReviewLogId() {
        return reviewLogId;
    }

    public String getAction() {
        return action;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public String getReviewRole() {
        return reviewRole;
    }

    public String getReason() {
        return reason;
    }

    public String getReviewedAt() {
        return reviewedAt;
    }
}
