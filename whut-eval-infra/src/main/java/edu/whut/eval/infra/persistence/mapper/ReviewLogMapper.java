package edu.whut.eval.infra.persistence.mapper;

import edu.whut.eval.infra.persistence.dataobject.ReviewLogDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 审核轨迹 MyBatis Mapper。
 */
@Mapper
public interface ReviewLogMapper {

    @Select("SELECT id, application_id, action, reviewer_id, review_role, reason, reviewed_at FROM application_review_log WHERE application_id = #{applicationId} ORDER BY reviewed_at ASC")
    List<ReviewLogDO> selectByApplicationId(@Param("applicationId") Long applicationId);

    @Insert("INSERT INTO application_review_log (application_id, action, reviewer_id, review_role, reason, reviewed_at) VALUES (#{applicationId}, #{action}, #{reviewerId}, #{reviewRole}, #{reason}, #{reviewedAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ReviewLogDO reviewLogDO);

    /**
     * 统计当前审核人今日各动作的审核次数。
     */
    @Select("SELECT action, COUNT(*) AS cnt FROM application_review_log WHERE reviewer_id = #{reviewerId} AND reviewed_at >= #{todayStart} GROUP BY action")
    List<Map<String, Object>> countTodayByAction(@Param("reviewerId") Long reviewerId,
                                                  @Param("todayStart") LocalDateTime todayStart);
}
