package edu.whut.eval.interfaces.review.request;

import jakarta.validation.constraints.NotNull;

/**
 * 审批通过请求。
 */
public class ApproveRequest {

    private String comment;

    @NotNull
    private Long expectedVersion;

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Long getExpectedVersion() {
        return expectedVersion;
    }

    public void setExpectedVersion(Long expectedVersion) {
        this.expectedVersion = expectedVersion;
    }
}
