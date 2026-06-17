package edu.whut.eval.application.review.command;

/**
 * 审批拒绝命令。
 */
public class RejectApplicationCommand {

    private final Long applicationId;
    private final String reason;
    private final Long expectedVersion;

    public RejectApplicationCommand(Long applicationId, String reason, Long expectedVersion) {
        this.applicationId = applicationId;
        this.reason = reason;
        this.expectedVersion = expectedVersion;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public String getReason() {
        return reason;
    }

    public Long getExpectedVersion() {
        return expectedVersion;
    }
}
