package edu.whut.eval.infra.persistence.query;

import java.time.LocalDateTime;

/**
 * 审核列表查询行对象，对应 MyBatis 查询结果映射。
 */
public class ReviewQueryRow {

    private Long applicationId;
    private Long applicantUserId;
    private String applicantUserName;
    private String applicantUserNo;
    private Long orgUnitId;
    private String orgUnitName;
    private String categoryCode;
    private String itemCode;
    private String title;
    private String status;
    private LocalDateTime submittedAt;
    private String currentReviewNode;

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getApplicantUserId() {
        return applicantUserId;
    }

    public void setApplicantUserId(Long applicantUserId) {
        this.applicantUserId = applicantUserId;
    }

    public String getApplicantUserName() {
        return applicantUserName;
    }

    public void setApplicantUserName(String applicantUserName) {
        this.applicantUserName = applicantUserName;
    }

    public String getApplicantUserNo() {
        return applicantUserNo;
    }

    public void setApplicantUserNo(String applicantUserNo) {
        this.applicantUserNo = applicantUserNo;
    }

    public Long getOrgUnitId() {
        return orgUnitId;
    }

    public void setOrgUnitId(Long orgUnitId) {
        this.orgUnitId = orgUnitId;
    }

    public String getOrgUnitName() {
        return orgUnitName;
    }

    public void setOrgUnitName(String orgUnitName) {
        this.orgUnitName = orgUnitName;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getItemCode() {
        return itemCode;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getCurrentReviewNode() {
        return currentReviewNode;
    }

    public void setCurrentReviewNode(String currentReviewNode) {
        this.currentReviewNode = currentReviewNode;
    }
}
