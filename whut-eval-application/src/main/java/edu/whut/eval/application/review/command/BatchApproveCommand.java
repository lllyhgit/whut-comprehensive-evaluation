package edu.whut.eval.application.review.command;

import java.util.List;

/**
 * 批量审批通过命令。
 */
public class BatchApproveCommand {

    private final List<Long> applicationIds;
    private final String comment;

    public BatchApproveCommand(List<Long> applicationIds, String comment) {
        this.applicationIds = List.copyOf(applicationIds);
        this.comment = comment;
    }

    public List<Long> getApplicationIds() {
        return applicationIds;
    }

    public String getComment() {
        return comment;
    }
}
