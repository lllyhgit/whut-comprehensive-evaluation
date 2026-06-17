package edu.whut.eval.application.review.query;

import java.util.List;

/**
 * 审核详情复合视图。
 * 将申请主体、申请人信息、附件列表、审核轨迹和可执行动作打包为一个整体。
 */
public class ReviewDetailView {

    private final ApplicationInfo application;
    private final ApplicantInfo applicant;
    private final List<AttachmentInfo> attachments;
    private final List<ReviewLogView> reviewLogs;
    private final List<String> allowedActions;

    public ReviewDetailView(ApplicationInfo application,
                            ApplicantInfo applicant,
                            List<AttachmentInfo> attachments,
                            List<ReviewLogView> reviewLogs,
                            List<String> allowedActions) {
        this.application = application;
        this.applicant = applicant;
        this.attachments = attachments == null ? List.of() : List.copyOf(attachments);
        this.reviewLogs = reviewLogs == null ? List.of() : List.copyOf(reviewLogs);
        this.allowedActions = allowedActions == null ? List.of() : List.copyOf(allowedActions);
    }

    public ApplicationInfo getApplication() {
        return application;
    }

    public ApplicantInfo getApplicant() {
        return applicant;
    }

    public List<AttachmentInfo> getAttachments() {
        return attachments;
    }

    public List<ReviewLogView> getReviewLogs() {
        return reviewLogs;
    }

    public List<String> getAllowedActions() {
        return allowedActions;
    }

    /**
     * 申请主体信息。
     */
    public static class ApplicationInfo {
        private final Long applicationId;
        private final String title;
        private final String description;
        private final String categoryCode;
        private final String itemCode;
        private final String academicYear;
        private final String term;
        private final String status;
        private final Long version;
        private final String submittedAt;
        private final String createdAt;
        private final String updatedAt;

        public ApplicationInfo(Long applicationId,
                               String title,
                               String description,
                               String categoryCode,
                               String itemCode,
                               String academicYear,
                               String term,
                               String status,
                               Long version,
                               String submittedAt,
                               String createdAt,
                               String updatedAt) {
            this.applicationId = applicationId;
            this.title = title;
            this.description = description;
            this.categoryCode = categoryCode;
            this.itemCode = itemCode;
            this.academicYear = academicYear;
            this.term = term;
            this.status = status;
            this.version = version;
            this.submittedAt = submittedAt;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }

        public Long getApplicationId() { return applicationId; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getCategoryCode() { return categoryCode; }
        public String getItemCode() { return itemCode; }
        public String getAcademicYear() { return academicYear; }
        public String getTerm() { return term; }
        public String getStatus() { return status; }
        public Long getVersion() { return version; }
        public String getSubmittedAt() { return submittedAt; }
        public String getCreatedAt() { return createdAt; }
        public String getUpdatedAt() { return updatedAt; }
    }

    /**
     * 申请人信息。
     */
    public static class ApplicantInfo {
        private final Long userId;
        private final String userName;
        private final String userNo;
        private final Long orgUnitId;
        private final String orgUnitName;

        public ApplicantInfo(Long userId,
                             String userName,
                             String userNo,
                             Long orgUnitId,
                             String orgUnitName) {
            this.userId = userId;
            this.userName = userName;
            this.userNo = userNo;
            this.orgUnitId = orgUnitId;
            this.orgUnitName = orgUnitName;
        }

        public Long getUserId() { return userId; }
        public String getUserName() { return userName; }
        public String getUserNo() { return userNo; }
        public Long getOrgUnitId() { return orgUnitId; }
        public String getOrgUnitName() { return orgUnitName; }
    }

    /**
     * 附件摘要信息。
     */
    public static class AttachmentInfo {
        private final String fileId;
        private final String originalFilename;
        private final String contentType;
        private final long size;
        private final String sourceType;

        public AttachmentInfo(String fileId,
                              String originalFilename,
                              String contentType,
                              long size,
                              String sourceType) {
            this.fileId = fileId;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.size = size;
            this.sourceType = sourceType;
        }

        public String getFileId() { return fileId; }
        public String getOriginalFilename() { return originalFilename; }
        public String getContentType() { return contentType; }
        public long getSize() { return size; }
        public String getSourceType() { return sourceType; }
    }
}
