package edu.whut.eval.application.review.query;

/**
 * 审核列表对外查询视图。
 */
public class ReviewApplicationListView {

    private final Long applicationId;
    private final Long applicantUserId;
    private final String applicantUserName;
    private final String applicantUserNo;
    private final Long orgUnitId;
    private final String orgUnitName;
    private final String categoryCode;
    private final String itemCode;
    private final String title;
    private final String status;
    private final String submittedAt;
    private final String currentReviewNode;

    public ReviewApplicationListView(Long applicationId,
                                      Long applicantUserId,
                                      String applicantUserName,
                                      String applicantUserNo,
                                      Long orgUnitId,
                                      String orgUnitName,
                                      String categoryCode,
                                      String itemCode,
                                      String title,
                                      String status,
                                      String submittedAt,
                                      String currentReviewNode) {
        this.applicationId = applicationId;
        this.applicantUserId = applicantUserId;
        this.applicantUserName = applicantUserName;
        this.applicantUserNo = applicantUserNo;
        this.orgUnitId = orgUnitId;
        this.orgUnitName = orgUnitName;
        this.categoryCode = categoryCode;
        this.itemCode = itemCode;
        this.title = title;
        this.status = status;
        this.submittedAt = submittedAt;
        this.currentReviewNode = currentReviewNode;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public Long getApplicantUserId() {
        return applicantUserId;
    }

    public String getApplicantUserName() {
        return applicantUserName;
    }

    public String getApplicantUserNo() {
        return applicantUserNo;
    }

    public Long getOrgUnitId() {
        return orgUnitId;
    }

    public String getOrgUnitName() {
        return orgUnitName;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public String getItemCode() {
        return itemCode;
    }

    public String getTitle() {
        return title;
    }

    public String getStatus() {
        return status;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }

    public String getCurrentReviewNode() {
        return currentReviewNode;
    }
}
