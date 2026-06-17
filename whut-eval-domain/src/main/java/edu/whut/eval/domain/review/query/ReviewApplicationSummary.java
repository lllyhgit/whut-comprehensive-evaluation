package edu.whut.eval.domain.review.query;

import java.time.Instant;

/**
 * 审核列表查询结果的领域记录。
 */
public record ReviewApplicationSummary(Long applicationId,
                                        Long applicantUserId,
                                        String applicantUserName,
                                        String applicantUserNo,
                                        Long orgUnitId,
                                        String orgUnitName,
                                        String categoryCode,
                                        String itemCode,
                                        String title,
                                        String status,
                                        Instant submittedAt,
                                        String currentReviewNode) {
}
