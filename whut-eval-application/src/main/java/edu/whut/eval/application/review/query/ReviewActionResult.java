package edu.whut.eval.application.review.query;

/**
 * 单条审核动作结果视图。
 */
public class ReviewActionResult {

    private final Long applicationId;
    private final String status;
    private final Long version;
    private final Long reviewLogId;
    private final String reviewedAt;

    public ReviewActionResult(Long applicationId, String status, Long version, Long reviewLogId, String reviewedAt) {
        this.applicationId = applicationId;
        this.status = status;
        this.version = version;
        this.reviewLogId = reviewLogId;
        this.reviewedAt = reviewedAt;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public String getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }

    public Long getReviewLogId() {
        return reviewLogId;
    }

    public String getReviewedAt() {
        return reviewedAt;
    }
}
