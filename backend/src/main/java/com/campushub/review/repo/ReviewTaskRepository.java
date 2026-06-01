package com.campushub.review.repo;

import com.campushub.review.domain.ReviewTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface ReviewTaskRepository extends JpaRepository<ReviewTask, Long> {

    List<ReviewTask> findByReviewerIdAndStatus(Long reviewerId, String status);

    /** 超时未决的待审任务（驱动自动升级） */
    List<ReviewTask> findByStatusAndDueAtBefore(String status, OffsetDateTime before);
}
