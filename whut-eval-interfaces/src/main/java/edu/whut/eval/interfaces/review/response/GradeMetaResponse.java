package edu.whut.eval.interfaces.review.response;

import java.util.List;

/**
 * 审核列表页年级/组织过滤元数据响应。
 */
public class GradeMetaResponse {

    private List<String> gradeList;
    private List<OrgUnitMeta> orgUnitList;
    private Long defaultOrgUnitId;

    public List<String> getGradeList() {
        return gradeList;
    }

    public void setGradeList(List<String> gradeList) {
        this.gradeList = gradeList;
    }

    public List<OrgUnitMeta> getOrgUnitList() {
        return orgUnitList;
    }

    public void setOrgUnitList(List<OrgUnitMeta> orgUnitList) {
        this.orgUnitList = orgUnitList;
    }

    public Long getDefaultOrgUnitId() {
        return defaultOrgUnitId;
    }

    public void setDefaultOrgUnitId(Long defaultOrgUnitId) {
        this.defaultOrgUnitId = defaultOrgUnitId;
    }

    /**
     * 组织单元元数据。
     */
    public static class OrgUnitMeta {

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
}
