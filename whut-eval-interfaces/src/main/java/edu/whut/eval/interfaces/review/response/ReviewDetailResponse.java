package edu.whut.eval.interfaces.review.response;

import java.util.List;

/**
 * 审核详情响应。
 * 对齐 ReviewDetailView 的嵌套结构，供 Jackson 序列化。
 */
public class ReviewDetailResponse {

    private ApplicationInfo application;
    private ApplicantInfo applicant;
    private List<AttachmentInfo> attachments;
    private List<ReviewLogResponse> reviewLogs;
    private List<String> allowedActions;

    public ApplicationInfo getApplication() { return application; }
    public void setApplication(ApplicationInfo application) { this.application = application; }

    public ApplicantInfo getApplicant() { return applicant; }
    public void setApplicant(ApplicantInfo applicant) { this.applicant = applicant; }

    public List<AttachmentInfo> getAttachments() { return attachments; }
    public void setAttachments(List<AttachmentInfo> attachments) { this.attachments = attachments; }

    public List<ReviewLogResponse> getReviewLogs() { return reviewLogs; }
    public void setReviewLogs(List<ReviewLogResponse> reviewLogs) { this.reviewLogs = reviewLogs; }

    public List<String> getAllowedActions() { return allowedActions; }
    public void setAllowedActions(List<String> allowedActions) { this.allowedActions = allowedActions; }

    /**
     * 申请主体信息。
     */
    public static class ApplicationInfo {
        private Long applicationId;
        private String title;
        private String description;
        private String categoryCode;
        private String itemCode;
        private String academicYear;
        private String term;
        private String status;
        private Long version;
        private String submittedAt;
        private String createdAt;
        private String updatedAt;

        public Long getApplicationId() { return applicationId; }
        public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getCategoryCode() { return categoryCode; }
        public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }

        public String getItemCode() { return itemCode; }
        public void setItemCode(String itemCode) { this.itemCode = itemCode; }

        public String getAcademicYear() { return academicYear; }
        public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

        public String getTerm() { return term; }
        public void setTerm(String term) { this.term = term; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public Long getVersion() { return version; }
        public void setVersion(Long version) { this.version = version; }

        public String getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(String submittedAt) { this.submittedAt = submittedAt; }

        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

        public String getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
    }

    /**
     * 申请人信息。
     */
    public static class ApplicantInfo {
        private Long userId;
        private String userName;
        private String userNo;
        private Long orgUnitId;
        private String orgUnitName;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }

        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }

        public String getUserNo() { return userNo; }
        public void setUserNo(String userNo) { this.userNo = userNo; }

        public Long getOrgUnitId() { return orgUnitId; }
        public void setOrgUnitId(Long orgUnitId) { this.orgUnitId = orgUnitId; }

        public String getOrgUnitName() { return orgUnitName; }
        public void setOrgUnitName(String orgUnitName) { this.orgUnitName = orgUnitName; }
    }

    /**
     * 附件摘要信息。
     */
    public static class AttachmentInfo {
        private String fileId;
        private String originalFilename;
        private String contentType;
        private long size;
        private String sourceType;

        public String getFileId() { return fileId; }
        public void setFileId(String fileId) { this.fileId = fileId; }

        public String getOriginalFilename() { return originalFilename; }
        public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

        public String getContentType() { return contentType; }
        public void setContentType(String contentType) { this.contentType = contentType; }

        public long getSize() { return size; }
        public void setSize(long size) { this.size = size; }

        public String getSourceType() { return sourceType; }
        public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    }
}
