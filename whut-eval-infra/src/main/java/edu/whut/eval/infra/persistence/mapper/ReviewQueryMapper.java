package edu.whut.eval.infra.persistence.mapper;

import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;
import edu.whut.eval.infra.persistence.query.ReviewOrgUnitRow;
import edu.whut.eval.infra.persistence.query.ReviewQueryRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.SelectProvider;

import java.util.List;
import java.util.Map;

/**
 * 审核列表查询 Mapper。
 */
@Mapper
public interface ReviewQueryMapper {

    /**
     * 统计当前审核人在授权范围和业务过滤条件下可见的申请总数。
     */
    @SelectProvider(type = ReviewQuerySqlProvider.class, method = "buildCountAccessibleApplications")
    long countAccessibleApplications(@Param("expression") String expression,
                                     @Param("parameters") Map<String, Object> parameters,
                                     @Param("query") ReviewApplicationPageQuery query);

    /**
     * 分页查询当前审核人在授权范围和业务过滤条件下可见的申请列表。
     */
    @SelectProvider(type = ReviewQuerySqlProvider.class, method = "buildSelectAccessibleApplications")
    List<ReviewQueryRow> selectAccessibleApplications(@Param("expression") String expression,
                                                       @Param("parameters") Map<String, Object> parameters,
                                                       @Param("query") ReviewApplicationPageQuery query,
                                                       @Param("offset") long offset,
                                                       @Param("limit") long limit);

    /**
     * 统计授权范围内指定状态的申请总数。
     */
    @SelectProvider(type = ReviewQuerySqlProvider.class, method = "buildCountByStatus")
    long countByStatus(@Param("expression") String expression,
                       @Param("parameters") Map<String, Object> parameters,
                       @Param("status") String status);

    /**
     * 查询授权范围内所有不重复的学年。
     */
    @SelectProvider(type = ReviewQuerySqlProvider.class, method = "buildSelectAccessibleAcademicYears")
    List<String> selectAccessibleAcademicYears(@Param("expression") String expression,
                                                @Param("parameters") Map<String, Object> parameters);

    /**
     * 查询授权范围内涉及的组织单元。
     */
    @SelectProvider(type = ReviewQuerySqlProvider.class, method = "buildSelectAccessibleOrgUnits")
    List<ReviewOrgUnitRow> selectAccessibleOrgUnits(@Param("expression") String expression,
                                                     @Param("parameters") Map<String, Object> parameters);
}
