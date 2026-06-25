package edu.whut.eval.infra.persistence.mapper;

import edu.whut.eval.domain.review.query.ReviewApplicationPageQuery;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 审核列表查询 SQL Provider。
 * 使用派生表将 org_unit.path 暴露为 org_path 列，使 A 组范围管线生成的 SQL 片段能正确匹配。
 */
public class ReviewQuerySqlProvider {

    /**
     * 派生表：将 application_submission、iam_user、org_unit 三表做 LEFT JOIN，
     * 并通过自连接 org_unit 的 parent_id 链构造 ID-based org_path（如 /2001/2002/2005/2010/），
     * 使得 A 组的 {@code org_path LIKE '%/{orgSubtreeRootId}/%'} 范围 SQL 能够正确命中。
     * 自连接深度为 5 层（学校→学院→年级→系→班级），覆盖当前组织树的最大层级。
     */
    private static final String DERIVED_TABLE =
            "(SELECT app.*, u.user_name, u.user_no, o1.unit_name, " +
            "CONCAT(" +
            "  COALESCE(CONCAT('/', o5.id), ''), " +
            "  COALESCE(CONCAT('/', o4.id), ''), " +
            "  COALESCE(CONCAT('/', o3.id), ''), " +
            "  COALESCE(CONCAT('/', o2.id), ''), " +
            "  '/', o1.id, '/'" +
            ") AS org_path " +
            "FROM application_submission app " +
            "LEFT JOIN iam_user u ON app.applicant_user_id = u.id " +
            "LEFT JOIN org_unit o1 ON app.org_unit_id = o1.id " +
            "LEFT JOIN org_unit o2 ON o1.parent_id = o2.id " +
            "LEFT JOIN org_unit o3 ON o2.parent_id = o3.id " +
            "LEFT JOIN org_unit o4 ON o3.parent_id = o4.id " +
            "LEFT JOIN org_unit o5 ON o4.parent_id = o5.id) t";

    private static final String SELECT_COLUMNS =
            "t.application_id AS applicationId, " +
            "t.applicant_user_id AS applicantUserId, " +
            "t.user_name AS applicantUserName, " +
            "t.user_no AS applicantUserNo, " +
            "t.org_unit_id AS orgUnitId, " +
            "t.unit_name AS orgUnitName, " +
            "t.category_code AS categoryCode, " +
            "t.item_code AS itemCode, " +
            "t.title AS title, " +
            "t.status AS status, " +
            "t.submitted_at AS submittedAt, " +
            "COALESCE(" +
            "  (SELECT rl.review_role FROM application_review_log rl " +
            "   WHERE rl.application_id = t.application_id " +
            "   ORDER BY rl.reviewed_at DESC LIMIT 1), " +
            "  CASE t.status " +
            "    WHEN 'SUBMITTED' THEN '待审核' " +
            "    WHEN 'DRAFT' THEN '草稿' " +
            "    WHEN 'RETURNED' THEN '待学生修改' " +
            "    ELSE t.status " +
            "  END" +
            ") AS currentReviewNode";

    /**
     * 生成审核列表 count SQL。
     */
    public String buildCountAccessibleApplications(Map<String, Object> params) {
        return buildSql("SELECT COUNT(1) FROM " + DERIVED_TABLE, params, false);
    }

    /**
     * 生成审核列表分页查询 SQL。
     */
    public String buildSelectAccessibleApplications(Map<String, Object> params) {
        return buildSql("SELECT " + SELECT_COLUMNS + " FROM " + DERIVED_TABLE, params, true);
    }

    /**
     * 统计授权范围内指定状态的申请总数。
     */
    public String buildCountByStatus(Map<String, Object> params) {
        String expression = params == null ? "" : (String) params.get("expression");
        String status = params == null ? null : (String) params.get("status");
        StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM " + DERIVED_TABLE);
        List<String> conditions = new ArrayList<>();
        if (expression != null && !expression.isBlank()) {
            conditions.add("(" + expression + ")");
        }
        if (status != null && !status.isBlank()) {
            conditions.add("t.status = #{status}");
        }
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        return sql.toString();
    }

    /**
     * 查询授权范围内所有不重复的学年。
     */
    public String buildSelectAccessibleAcademicYears(Map<String, Object> params) {
        String expression = params == null ? "" : (String) params.get("expression");
        StringBuilder sql = new StringBuilder("SELECT DISTINCT t.academic_year FROM " + DERIVED_TABLE);
        if (expression != null && !expression.isBlank()) {
            sql.append(" WHERE (").append(expression).append(")");
        }
        sql.append(" ORDER BY t.academic_year DESC");
        return sql.toString();
    }

    /**
     * 查询授权范围内涉及的组织单元及其元数据。
     */
    public String buildSelectAccessibleOrgUnits(Map<String, Object> params) {
        String expression = params == null ? "" : (String) params.get("expression");
        StringBuilder sql = new StringBuilder(
                "SELECT DISTINCT t.org_unit_id AS orgUnitId, t.unit_name AS orgUnitName, " +
                "COALESCE(org.unit_type, '') AS orgUnitType " +
                "FROM " + DERIVED_TABLE +
                " LEFT JOIN org_unit org ON t.org_unit_id = org.id");
        if (expression != null && !expression.isBlank()) {
            sql.append(" WHERE (").append(expression).append(")");
        }
        sql.append(" ORDER BY t.unit_name ASC");
        return sql.toString();
    }

    /**
     * 范围条件与业务过滤条件使用 AND 组合，保证业务筛选只会在授权范围内进一步收窄。
     */
    private String buildSql(String selectFromSql, Map<String, Object> params, boolean paged) {
        String expression = params == null ? "" : (String) params.get("expression");
        ReviewApplicationPageQuery query = params == null ? null : (ReviewApplicationPageQuery) params.get("query");
        List<String> conditions = new ArrayList<>();
        if (expression != null && !expression.isBlank()) {
            conditions.add("(" + expression + ")");
        }
        appendQueryFilters(conditions, query);

        StringBuilder sql = new StringBuilder(selectFromSql);
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        if (paged) {
            sql.append(" ORDER BY t.submitted_at DESC, t.application_id DESC");
            sql.append(" LIMIT #{limit} OFFSET #{offset}");
        }
        return sql.toString();
    }

    /**
     * 追加业务过滤条件（不参与范围计算）。
     */
    private void appendQueryFilters(List<String> conditions, ReviewApplicationPageQuery query) {
        if (query == null) {
            return;
        }
        if (query.getStatus() != null && !query.getStatus().isBlank()) {
            conditions.add("t.status = #{query.status}");
        }
        if (query.getAcademicYear() != null && !query.getAcademicYear().isBlank()) {
            conditions.add("t.academic_year = #{query.academicYear}");
        }
        if (query.getTerm() != null && !query.getTerm().isBlank()) {
            conditions.add("t.term = #{query.term}");
        }
        if (query.getCategoryCode() != null && !query.getCategoryCode().isBlank()) {
            conditions.add("t.category_code = #{query.categoryCode}");
        }
        if (query.getItemCode() != null && !query.getItemCode().isBlank()) {
            conditions.add("t.item_code = #{query.itemCode}");
        }
        if (query.getOrgUnitId() != null) {
            conditions.add("t.org_unit_id = #{query.orgUnitId}");
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            conditions.add("(t.user_name LIKE CONCAT('%', #{query.keyword}, '%') OR t.user_no LIKE CONCAT('%', #{query.keyword}, '%'))");
        }
    }
}
