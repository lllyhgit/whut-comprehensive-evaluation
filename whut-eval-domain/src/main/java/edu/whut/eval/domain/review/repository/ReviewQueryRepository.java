package edu.whut.eval.domain.review.repository;

import edu.whut.eval.domain.application.query.ApplicationAccessContext;
import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;
import edu.whut.eval.domain.review.query.ReviewApplicationSummary;
import edu.whut.eval.domain.review.query.ReviewOrgUnitMeta;
import edu.whut.eval.domain.shared.PageResult;

import java.util.List;

/**
 * 审核列表查询仓储。
 * 负责在授权范围规则内分页查询审核人可见的申请。
 */
public interface ReviewQueryRepository {

    /**
     * 分页查询当前审核人在授权范围内可见的申请列表。
     */
    PageResult<ReviewApplicationSummary> pageAccessibleApplications(ApplicationAccessContext accessContext,
                                                                     ReviewApplicationPageQuery query);

    /**
     * 统计授权范围内指定状态的申请数量。
     */
    long countByStatus(ApplicationAccessContext accessContext, String status);

    /**
     * 查询授权范围内所有不重复的学年。
     */
    List<String> getAccessibleAcademicYears(ApplicationAccessContext accessContext);

    /**
     * 查询授权范围内涉及的组织单元及其元数据。
     */
    List<ReviewOrgUnitMeta> getAccessibleOrgUnits(ApplicationAccessContext accessContext);
}
