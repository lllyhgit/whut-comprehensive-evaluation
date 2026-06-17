package edu.whut.eval.application.review.query;

/**
 * 审核工作台摘要视图。
 */
public class ReviewWorkbenchView {

    private final int pendingCount;
    private final int approvedToday;
    private final int returnedToday;
    private final int rejectedToday;
    private final int processedToday;

    public ReviewWorkbenchView(int pendingCount, int approvedToday, int returnedToday,
                               int rejectedToday, int processedToday) {
        this.pendingCount = pendingCount;
        this.approvedToday = approvedToday;
        this.returnedToday = returnedToday;
        this.rejectedToday = rejectedToday;
        this.processedToday = processedToday;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    public int getApprovedToday() {
        return approvedToday;
    }

    public int getReturnedToday() {
        return returnedToday;
    }

    public int getRejectedToday() {
        return rejectedToday;
    }

    public int getProcessedToday() {
        return processedToday;
    }
}
