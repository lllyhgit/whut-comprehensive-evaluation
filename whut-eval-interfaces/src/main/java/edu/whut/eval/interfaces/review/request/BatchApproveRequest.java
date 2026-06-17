package edu.whut.eval.interfaces.review.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 批量审批通过请求。
 */
public class BatchApproveRequest {

    @NotNull
    @Size(min = 1, message = "至少传入一条申请 ID")
    private List<Long> applicationIds;

    private String comment;

    public List<Long> getApplicationIds() {
        return applicationIds;
    }

    public void setApplicationIds(List<Long> applicationIds) {
        this.applicationIds = applicationIds;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
