package edu.whut.eval.infra.persistence.query;

/**
 * 可访问组织单元行对象，对应 C-2 组织元数据查询结果映射。
 */
public class ReviewOrgUnitRow {

    private Long orgUnitId;
    private String orgUnitName;
    private String orgUnitType;

    public Long getOrgUnitId() {
        return orgUnitId;
    }

    public void setOrgUnitId(Long orgUnitId) {
        this.orgUnitId = orgUnitId;
    }

    public String getOrgUnitName() {
        return orgUnitName;
    }

    public void setOrgUnitName(String orgUnitName) {
        this.orgUnitName = orgUnitName;
    }

    public String getOrgUnitType() {
        return orgUnitType;
    }

    public void setOrgUnitType(String orgUnitType) {
        this.orgUnitType = orgUnitType;
    }
}
