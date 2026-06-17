package edu.whut.eval.application.review.query;

import java.util.List;

/**
 * 审核列表页年级/组织过滤元数据视图。
 */
public class GradeMetaView {

    private final List<String> gradeList;
    private final List<OrgUnitMeta> orgUnitList;
    private final Long defaultOrgUnitId;

    public GradeMetaView(List<String> gradeList, List<OrgUnitMeta> orgUnitList, Long defaultOrgUnitId) {
        this.gradeList = gradeList == null ? List.of() : List.copyOf(gradeList);
        this.orgUnitList = orgUnitList == null ? List.of() : List.copyOf(orgUnitList);
        this.defaultOrgUnitId = defaultOrgUnitId;
    }

    public List<String> getGradeList() {
        return gradeList;
    }

    public List<OrgUnitMeta> getOrgUnitList() {
        return orgUnitList;
    }

    public Long getDefaultOrgUnitId() {
        return defaultOrgUnitId;
    }

    /**
     * 组织单元元数据。
     */
    public static class OrgUnitMeta {

        private final Long orgUnitId;
        private final String orgUnitName;
        private final String orgUnitType;

        public OrgUnitMeta(Long orgUnitId, String orgUnitName, String orgUnitType) {
            this.orgUnitId = orgUnitId;
            this.orgUnitName = orgUnitName;
            this.orgUnitType = orgUnitType;
        }

        public Long getOrgUnitId() {
            return orgUnitId;
        }

        public String getOrgUnitName() {
            return orgUnitName;
        }

        public String getOrgUnitType() {
            return orgUnitType;
        }
    }
}
