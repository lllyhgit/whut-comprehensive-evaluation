package edu.whut.eval.infra.persistence.repository;

import edu.whut.eval.domain.review.model.ReviewAction;
import edu.whut.eval.domain.review.model.ReviewLog;
import edu.whut.eval.domain.review.repository.ReviewLogRepository;
import edu.whut.eval.infra.persistence.dataobject.ReviewLogDO;
import edu.whut.eval.infra.persistence.mapper.ReviewLogMapper;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class MybatisReviewLogRepository implements ReviewLogRepository {

    private final ReviewLogMapper reviewLogMapper;

    public MybatisReviewLogRepository(ReviewLogMapper reviewLogMapper) {
        this.reviewLogMapper = reviewLogMapper;
    }

    @Override
    public List<ReviewLog> findByApplicationId(Long applicationId) {
        return reviewLogMapper.selectByApplicationId(applicationId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Map<String, Integer> countTodayActions(Long reviewerId) {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        List<Map<String, Object>> rows = reviewLogMapper.countTodayByAction(reviewerId, todayStart);
        Map<String, Integer> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            String action = (String) row.get("action");
            Object cnt = row.get("cnt");
            int count = cnt instanceof Number ? ((Number) cnt).intValue() : 0;
            result.put(action, count);
        }
        return result;
    }

    @Override
    public ReviewLog save(ReviewLog reviewLog) {
        ReviewLogDO reviewLogDO = toDataObject(reviewLog);
        reviewLogMapper.insert(reviewLogDO);
        return toDomain(reviewLogDO);
    }

    private ReviewLog toDomain(ReviewLogDO reviewLogDO) {
        return new ReviewLog(
                reviewLogDO.getId(),
                reviewLogDO.getApplicationId(),
                ReviewAction.valueOf(reviewLogDO.getAction()),
                reviewLogDO.getReviewerId(),
                reviewLogDO.getReviewRole(),
                reviewLogDO.getReason(),
                toInstant(reviewLogDO.getReviewedAt())
        );
    }

    private ReviewLogDO toDataObject(ReviewLog reviewLog) {
        ReviewLogDO reviewLogDO = new ReviewLogDO();
        reviewLogDO.setId(reviewLog.getReviewLogId());
        reviewLogDO.setApplicationId(reviewLog.getApplicationId());
        reviewLogDO.setAction(reviewLog.getAction().name());
        reviewLogDO.setReviewerId(reviewLog.getReviewerId());
        reviewLogDO.setReviewRole(reviewLog.getReviewRole());
        reviewLogDO.setReason(reviewLog.getReason());
        reviewLogDO.setReviewedAt(toLocalDateTime(reviewLog.getReviewedAt()));
        return reviewLogDO;
    }

    private Instant toInstant(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.atZone(ZoneId.systemDefault()).toInstant();
    }

    private LocalDateTime toLocalDateTime(Instant instant) {
        if (instant == null) {
            return null;
        }
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }
}
