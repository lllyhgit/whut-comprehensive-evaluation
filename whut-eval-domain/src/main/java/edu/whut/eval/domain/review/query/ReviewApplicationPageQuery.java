package edu.whut.eval.domain.review.query;

/**
 * 审核列表分页查询对象。
 * 业务过滤条件与授权范围条件在 Repository 中以 AND 方式组合。
 */
public class ReviewApplicationPageQuery {

    private final long pageNo;
    private final long pageSize;
    private final String status;
    private final String academicYear;
    private final String term;
    private final String categoryCode;
    private final String itemCode;
    private final String keyword;
    private final Long orgUnitId;

    public ReviewApplicationPageQuery(long pageNo,
                                       long pageSize,
                                       String status,
                                       String academicYear,
                                       String term,
                                       String categoryCode,
                                       String itemCode,
                                       String keyword,
                                       Long orgUnitId) {
        if (pageNo < 1) {
            throw new IllegalArgumentException("pageNo must be greater than 0");
        }
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be greater than 0");
        }
        this.pageNo = pageNo;
        this.pageSize = pageSize;
        this.status = status;
        this.academicYear = academicYear;
        this.term = term;
        this.categoryCode = categoryCode;
        this.itemCode = itemCode;
        this.keyword = keyword;
        this.orgUnitId = orgUnitId;
    }

    public long getPageNo() {
        return pageNo;
    }

    public long getPageSize() {
        return pageSize;
    }

    public String getStatus() {
        return status;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public String getTerm() {
        return term;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public String getItemCode() {
        return itemCode;
    }

    public String getKeyword() {
        return keyword;
    }

    public Long getOrgUnitId() {
        return orgUnitId;
    }

    public long getOffset() {
        return (pageNo - 1) * pageSize;
    }
}
