package edu.whut.eval.domain.review.model;

/**
 * 审核动作类型。
 */
public enum ReviewAction {
    APPROVE("APPROVED"),
    RETURN("RETURNED"),
    REJECT("REJECTED");

    private final String displayName;

    ReviewAction(String displayName) {
        this.displayName = displayName;
    }

    /**
     * 返回与文档冻结字段一致的展示名称（过去分词形式）。
     * 用于 C-4 详情和 C-6 审核轨迹响应。
     */
    public String getDisplayName() {
        return displayName;
    }
}
