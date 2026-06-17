package edu.whut.eval.infra.persistence.repository;

import edu.whut.eval.application.review.service.FileAccessDescriptor;
import edu.whut.eval.application.review.service.FileAccessService;
import edu.whut.eval.common.exception.FileStorageException;
import edu.whut.eval.infra.persistence.dataobject.FileAssetDO;
import edu.whut.eval.infra.persistence.mapper.FileAssetMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 文件访问服务默认实现。
 * 批量查询 file_asset 表，从 storage_key / bucket 字段拼接占位 URL。
 *
 * <p>E 组交付 OSS 集成后，替换为生成签名 URL 的实现。</p>
 */
@Service
public class DefaultFileAccessService implements FileAccessService {

    private static final Logger logger = LoggerFactory.getLogger(DefaultFileAccessService.class);
    private static final String DEFAULT_ACCESS_MODE = "PUBLIC_URL";
    private static final String URL_TEMPLATE = "/files/%s/%s";

    private final FileAssetMapper fileAssetMapper;

    public DefaultFileAccessService(FileAssetMapper fileAssetMapper) {
        this.fileAssetMapper = fileAssetMapper;
    }

    @Override
    public Map<String, FileAccessDescriptor> resolveAccessUrls(Set<String> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return Collections.emptyMap();
        }
        if (fileIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<FileAssetDO> records;
        try {
            records = fileAssetMapper.selectByFileIds(List.copyOf(fileIds));
        } catch (DataAccessException e) {
            logger.error("Failed to query file_asset for fileIds: {}", fileIds, e);
            throw new FileStorageException("文件元数据查询失败，请联系管理员", e);
        }
        if (records == null) {
            return Collections.emptyMap();
        }
        Map<String, FileAccessDescriptor> result = new LinkedHashMap<>();
        for (FileAssetDO record : records) {
            String accessUrl = URL_TEMPLATE.formatted(record.getBucket(), record.getStorageKey());
            result.put(record.getFileId(), new FileAccessDescriptor(
                    record.getFileId(),
                    accessUrl,
                    DEFAULT_ACCESS_MODE,
                    null
            ));
        }
        return result;
    }
}
