package edu.whut.eval.domain.review.repository;

import java.util.Map;
import java.util.Set;

/**
 * 用户名称查询仓储。
 * 为审核轨迹等查询提供审核人姓名补全能力。
 */
public interface UserLookupRepository {

    /**
     * 批量查询用户名，返回 userId → userName 映射。
     */
    Map<Long, String> findUserNames(Set<Long> userIds);

    /**
     * 批量查询用户编号，返回 userId → userNo 映射。
     */
    Map<Long, String> findUserNos(Set<Long> userIds);
}
