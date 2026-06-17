package edu.whut.eval.application.review.query;

import java.util.List;

/**
 * 批量审批通过结果。
 */
public class BatchApproveResult {

    private final int totalCount;
    private final int successCount;
    private final int failedCount;
    private final List<FailedItem> failedItems;
    private final String processedAt;

    public BatchApproveResult(int totalCount, int successCount, int failedCount,
                              List<FailedItem> failedItems, String processedAt) {
        this.totalCount = totalCount;
        this.successCount = successCount;
        this.failedCount = failedCount;
        this.failedItems = failedItems == null ? List.of() : List.copyOf(failedItems);
        this.processedAt = processedAt;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public List<FailedItem> getFailedItems() {
        return failedItems;
    }

    public String getProcessedAt() {
        return processedAt;
    }

    /**
     * 单条失败明细。
     */
    public static class FailedItem {

        private final Long applicationId;
        private final String code;
        private final String message;

        public FailedItem(Long applicationId, String code, String message) {
            this.applicationId = applicationId;
            this.code = code;
            this.message = message;
        }

        public Long getApplicationId() {
            return applicationId;
        }

        public String getCode() {
            return code;
        }

        public String getMessage() {
            return message;
        }
    }
}
