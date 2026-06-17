package edu.whut.eval.application.review.command;

/**
 * 审批通过命令。
 */
public class ApproveApplicationCommand {

    private final Long applicationId;
    private final String comment;
    private final Long expectedVersion;

    public ApproveApplicationCommand(Long applicationId, String comment, Long expectedVersion) {
        this.applicationId = applicationId;
        this.comment = comment;
        this.expectedVersion = expectedVersion;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public String getComment() {
        return comment;
    }

    public Long getExpectedVersion() {
        return expectedVersion;
    }
}
