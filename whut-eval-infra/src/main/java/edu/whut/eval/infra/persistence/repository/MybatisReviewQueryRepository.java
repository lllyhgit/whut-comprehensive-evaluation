package edu.whut.eval.infra.persistence.repository;

import edu.whut.eval.application.auth.model.ApplicationScopePredicate;
import edu.whut.eval.application.auth.model.AuthorizationScopeSet;
import edu.whut.eval.application.auth.model.UserAuthorizationContext;
import edu.whut.eval.application.auth.service.AuthorizationScopeEvaluator;
import edu.whut.eval.application.auth.service.ScopePredicateBuilder;
import edu.whut.eval.domain.application.query.ApplicationAccessContext;
import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;
import edu.whut.eval.domain.review.query.ReviewApplicationSummary;
import edu.whut.eval.domain.review.query.ReviewOrgUnitMeta;
import edu.whut.eval.domain.review.repository.ReviewQueryRepository;
import edu.whut.eval.domain.shared.PageResult;
import edu.whut.eval.infra.persistence.mapper.ReviewQueryMapper;
import edu.whut.eval.infra.persistence.query.ReviewOrgUnitRow;
import edu.whut.eval.infra.persistence.query.ReviewQueryRow;
import edu.whut.eval.infra.security.sql.ApplicationScopeSqlTranslator;
import edu.whut.eval.infra.security.sql.SqlPredicateFragment;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 审核列表查询仓储实现。
 * 复用 A 组的四阶段范围管线：evaluate → predicate → translator → mapper。
 */
@Repository
public class MybatisReviewQueryRepository implements ReviewQueryRepository {

    private final AuthorizationScopeEvaluator authorizationScopeEvaluator;
    private final ScopePredicateBuilder scopePredicateBuilder;
    private final ApplicationScopeSqlTranslator applicationScopeSqlTranslator;
    private final ReviewQueryMapper reviewQueryMapper;

    public MybatisReviewQueryRepository(AuthorizationScopeEvaluator authorizationScopeEvaluator,
                                         ScopePredicateBuilder scopePredicateBuilder,
                                         ApplicationScopeSqlTranslator applicationScopeSqlTranslator,
                                         ReviewQueryMapper reviewQueryMapper) {
        this.authorizationScopeEvaluator = authorizationScopeEvaluator;
        this.scopePredicateBuilder = scopePredicateBuilder;
        this.applicationScopeSqlTranslator = applicationScopeSqlTranslator;
        this.reviewQueryMapper = reviewQueryMapper;
    }

    @Override
    public PageResult<ReviewApplicationSummary> pageAccessibleApplications(ApplicationAccessContext accessContext,
                                                                             ReviewApplicationPageQuery query) {
        SqlPredicateFragment fragment = evaluateScope(accessContext);

        long total = reviewQueryMapper.countAccessibleApplications(
                fragment.getExpression(),
                fragment.getParameters(),
                query
        );
        List<ReviewApplicationSummary> records = reviewQueryMapper.selectAccessibleApplications(
                        fragment.getExpression(),
                        fragment.getParameters(),
                        query,
                        query.getOffset(),
                        query.getPageSize()
                ).stream()
                .map(this::toDomain)
                .toList();
        return new PageResult<>(total, records);
    }

    @Override
    public long countByStatus(ApplicationAccessContext accessContext, String status) {
        SqlPredicateFragment fragment = evaluateScope(accessContext);
        return reviewQueryMapper.countByStatus(fragment.getExpression(), fragment.getParameters(), status);
    }

    @Override
    public List<String> getAccessibleAcademicYears(ApplicationAccessContext accessContext) {
        SqlPredicateFragment fragment = evaluateScope(accessContext);
        return reviewQueryMapper.selectAccessibleAcademicYears(fragment.getExpression(), fragment.getParameters());
    }

    @Override
    public List<ReviewOrgUnitMeta> getAccessibleOrgUnits(ApplicationAccessContext accessContext) {
        SqlPredicateFragment fragment = evaluateScope(accessContext);
        return reviewQueryMapper.selectAccessibleOrgUnits(fragment.getExpression(), fragment.getParameters())
                .stream()
                .map(row -> new ReviewOrgUnitMeta(row.getOrgUnitId(), row.getOrgUnitName(), row.getOrgUnitType()))
                .toList();
    }

    /**
     * 执行 A 组四阶段范围管线的前三个阶段（evaluate → build → translate），
     * 返回可直接注入 Mapper 的 SQL 片段。
     */
    private SqlPredicateFragment evaluateScope(ApplicationAccessContext accessContext) {
        UserAuthorizationContext authorizationContext = toAuthorizationContext(accessContext);
        AuthorizationScopeSet scopeSet = authorizationScopeEvaluator.evaluate(
                authorizationContext,
                accessContext.getPermissionCode()
        );
        ApplicationScopePredicate predicate = scopePredicateBuilder.buildForApplication(authorizationContext, scopeSet);
        return applicationScopeSqlTranslator.translate(authorizationContext, predicate);
    }

    private UserAuthorizationContext toAuthorizationContext(ApplicationAccessContext accessContext) {
        return new UserAuthorizationContext(
                accessContext.getUserId(),
                accessContext.getUserNo(),
                accessContext.getUserName(),
                accessContext.getIdentity(),
                accessContext.getRoles(),
                accessContext.getAuthorities(),
                accessContext.getScopeRules()
        );
    }

    private ReviewApplicationSummary toDomain(ReviewQueryRow row) {
        return new ReviewApplicationSummary(
                row.getApplicationId(),
                row.getApplicantUserId(),
                row.getApplicantUserName(),
                row.getApplicantUserNo(),
                row.getOrgUnitId(),
                row.getOrgUnitName(),
                row.getCategoryCode(),
                row.getItemCode(),
                row.getTitle(),
                row.getStatus(),
                toInstant(row.getSubmittedAt()),
                row.getCurrentReviewNode()
        );
    }

    private Instant toInstant(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.atZone(ZoneId.systemDefault()).toInstant();
    }
}
