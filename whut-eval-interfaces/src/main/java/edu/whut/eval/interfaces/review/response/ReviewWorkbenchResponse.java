package edu.whut.eval.interfaces.review.response;

/**
 * 审核工作台摘要响应。
 */
public class ReviewWorkbenchResponse {

    private int pendingCount;
    private int approvedToday;
    private int returnedToday;
    private int rejectedToday;
    private int processedToday;

    public int getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(int pendingCount) {
        this.pendingCount = pendingCount;
    }

    public int getApprovedToday() {
        return approvedToday;
    }

    public void setApprovedToday(int approvedToday) {
        this.approvedToday = approvedToday;
    }

    public int getReturnedToday() {
        return returnedToday;
    }

    public void setReturnedToday(int returnedToday) {
        this.returnedToday = returnedToday;
    }

    public int getRejectedToday() {
        return rejectedToday;
    }

    public void setRejectedToday(int rejectedToday) {
        this.rejectedToday = rejectedToday;
    }

    public int getProcessedToday() {
        return processedToday;
    }

    public void setProcessedToday(int processedToday) {
        this.processedToday = processedToday;
    }
}
