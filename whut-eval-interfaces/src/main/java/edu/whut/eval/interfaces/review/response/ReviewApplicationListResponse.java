package edu.whut.eval.interfaces.review.response;

/**
 * C-3 审核申请列表响应元素。
 * 字段冻结为 group-c-review-workflow.md 第 7 节 C-3 定义的 ReviewApplicationListItem。
 */
public class ReviewApplicationListResponse {

    private Long applicationId;
    private Long applicantUserId;
    private String applicantUserName;
    private String applicantUserNo;
    private String orgUnitName;
    private String categoryCode;
    private String itemCode;
    private String title;
    private String status;
    private String submittedAt;
    private String currentReviewNode;

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

    public Long getApplicantUserId() { return applicantUserId; }
    public void setApplicantUserId(Long applicantUserId) { this.applicantUserId = applicantUserId; }

    public String getApplicantUserName() { return applicantUserName; }
    public void setApplicantUserName(String applicantUserName) { this.applicantUserName = applicantUserName; }

    public String getApplicantUserNo() { return applicantUserNo; }
    public void setApplicantUserNo(String applicantUserNo) { this.applicantUserNo = applicantUserNo; }

    public String getOrgUnitName() { return orgUnitName; }
    public void setOrgUnitName(String orgUnitName) { this.orgUnitName = orgUnitName; }

    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(String submittedAt) { this.submittedAt = submittedAt; }

    public String getCurrentReviewNode() { return currentReviewNode; }
    public void setCurrentReviewNode(String currentReviewNode) { this.currentReviewNode = currentReviewNode; }
}
