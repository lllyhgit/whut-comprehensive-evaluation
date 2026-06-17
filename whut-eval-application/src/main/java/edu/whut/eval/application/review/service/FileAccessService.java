package edu.whut.eval.application.review.service;

import java.util.Map;
import java.util.Set;

/**
 * 文件访问服务接口。
 * 为审核模块提供附件的可访问 URL 解析能力。
 *
 * <p>C 组定义契约，默认实现读 file_asset 表；E 组交付后替换为 OSS 签名 URL 实现。</p>
 */
public interface FileAccessService {

    /**
     * 批量解析文件访问信息。
     *
     * @param fileIds 业务文件 ID 集合
     * @return fileId → 访问描述符映射，不存在的 fileId 不在映射中
     */
    Map<String, FileAccessDescriptor> resolveAccessUrls(Set<String> fileIds);

    /**
     * 单文件便捷方法。
     */
    default FileAccessDescriptor resolveAccessUrl(String fileId) {
        if (fileId == null || fileId.isBlank()) {
            return null;
        }
        Map<String, FileAccessDescriptor> result = resolveAccessUrls(Set.of(fileId));
        return result.get(fileId);
    }
}
