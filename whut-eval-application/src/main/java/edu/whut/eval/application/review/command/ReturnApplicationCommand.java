package edu.whut.eval.application.review.command;

/**
 * 退回补充命令。
 */
public class ReturnApplicationCommand {

    private final Long applicationId;
    private final String reason;
    private final Long expectedVersion;

    public ReturnApplicationCommand(Long applicationId, String reason, Long expectedVersion) {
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
