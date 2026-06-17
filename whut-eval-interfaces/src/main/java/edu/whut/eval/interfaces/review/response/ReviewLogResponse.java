package edu.whut.eval.interfaces.review.response;

/**
 * 审核轨迹响应。
 */
public class ReviewLogResponse {

    private Long reviewLogId;
    private String action;
    private Long reviewerId;
    private String reviewerName;
    private String reviewRole;
    private String reason;
    private String reviewedAt;

    public Long getReviewLogId() {
        return reviewLogId;
    }

    public void setReviewLogId(Long reviewLogId) {
        this.reviewLogId = reviewLogId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public String getReviewRole() {
        return reviewRole;
    }

    public void setReviewRole(String reviewRole) {
        this.reviewRole = reviewRole;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(String reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}
