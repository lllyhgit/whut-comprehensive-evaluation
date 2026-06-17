package edu.whut.eval.application.review.service;

import java.time.Instant;

/**
 * 文件访问描述符。
 * 应用层值对象，隔离 infra 层的 FileAssetDO 等持久化细节。
 */
public class FileAccessDescriptor {

    private final String fileId;
    private final String accessUrl;
    private final String accessMode;
    private final Instant expiresAt;

    public FileAccessDescriptor(String fileId, String accessUrl, String accessMode, Instant expiresAt) {
        this.fileId = fileId;
        this.accessUrl = accessUrl;
        this.accessMode = accessMode;
        this.expiresAt = expiresAt;
    }

    public String getFileId() { return fileId; }
    public String getAccessUrl() { return accessUrl; }
    public String getAccessMode() { return accessMode; }
    public Instant getExpiresAt() { return expiresAt; }
}
