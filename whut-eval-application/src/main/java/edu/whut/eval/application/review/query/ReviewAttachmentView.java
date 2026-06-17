package edu.whut.eval.application.review.query;

/**
 * 审核附件视图。
 * 为审核详情页提供附件展示所需的全部信息。
 */
public class ReviewAttachmentView {

    private final String fileId;
    private final String originalFilename;
    private final String contentType;
    private final long size;
    private final String sourceType;
    private final String accessUrl;
    private final String accessMode;
    private final String expiresAt;

    public ReviewAttachmentView(String fileId,
                                String originalFilename,
                                String contentType,
                                long size,
                                String sourceType,
                                String accessUrl,
                                String accessMode,
                                String expiresAt) {
        this.fileId = fileId;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.size = size;
        this.sourceType = sourceType;
        this.accessUrl = accessUrl;
        this.accessMode = accessMode;
        this.expiresAt = expiresAt;
    }

    public String getFileId() { return fileId; }
    public String getOriginalFilename() { return originalFilename; }
    public String getContentType() { return contentType; }
    public long getSize() { return size; }
    public String getSourceType() { return sourceType; }
    public String getAccessUrl() { return accessUrl; }
    public String getAccessMode() { return accessMode; }
    public String getExpiresAt() { return expiresAt; }
}
