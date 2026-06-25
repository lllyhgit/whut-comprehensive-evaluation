package edu.whut.eval.infra.persistence.repository;

import edu.whut.eval.domain.review.repository.UserLookupRepository;
import edu.whut.eval.infra.persistence.entity.IamUserDO;
import edu.whut.eval.infra.persistence.mapper.IamUserMapper;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 基于 IamUserMapper 的用户名称查询实现。
 */
@Repository
public class MybatisPlusUserLookupRepository implements UserLookupRepository {

    private final IamUserMapper iamUserMapper;

    public MybatisPlusUserLookupRepository(IamUserMapper iamUserMapper) {
        this.iamUserMapper = iamUserMapper;
    }

    @Override
    public Map<Long, String> findUserNames(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return iamUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(IamUserDO::getId, IamUserDO::getUserName));
    }

    @Override
    public Map<Long, String> findUserNos(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return iamUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(IamUserDO::getId, IamUserDO::getUserNo));
    }
}
