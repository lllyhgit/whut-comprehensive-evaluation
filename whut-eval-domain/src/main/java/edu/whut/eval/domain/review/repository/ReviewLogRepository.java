package edu.whut.eval.domain.review.repository;

import edu.whut.eval.domain.review.model.ReviewLog;

import java.util.List;
import java.util.Map;

/**
 * 审核轨迹仓储。
 */
public interface ReviewLogRepository {

    /**
     * 按申请 ID 查询审核轨迹，按时间升序排列。
     */
    List<ReviewLog> findByApplicationId(Long applicationId);

    /**
     * 保存一条审核轨迹。
     */
    ReviewLog save(ReviewLog reviewLog);

    /**
     * 统计当前审核人今日各动作的审核次数。
     *
     * @return action → count 映射，键为 {@code APPROVE/RETURN/REJECT}
     */
    Map<String, Integer> countTodayActions(Long reviewerId);
}
