package edu.whut.eval.application.review.event;

import org.springframework.context.ApplicationEvent;

import java.time.Instant;

/**
 * 申请审批通过事件，供 D 组订阅以触发最终成绩汇总。
 */
public class ApplicationApprovedEvent extends ApplicationEvent {

    private final Long applicationId;
    private final String categoryCode;
    private final String itemCode;
    private final Long applicantUserId;
    private final Long orgUnitId;
    private final String academicYear;
    private final Instant approvedAt;

    public ApplicationApprovedEvent(Object source,
                                    Long applicationId,
                                    String categoryCode,
                                    String itemCode,
                                    Long applicantUserId,
                                    Long orgUnitId,
                                    String academicYear,
                                    Instant approvedAt) {
        super(source);
        this.applicationId = applicationId;
        this.categoryCode = categoryCode;
        this.itemCode = itemCode;
        this.applicantUserId = applicantUserId;
        this.orgUnitId = orgUnitId;
        this.academicYear = academicYear;
        this.approvedAt = approvedAt;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public String getItemCode() {
        return itemCode;
    }

    public Long getApplicantUserId() {
        return applicantUserId;
    }

    public Long getOrgUnitId() {
        return orgUnitId;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }
}
