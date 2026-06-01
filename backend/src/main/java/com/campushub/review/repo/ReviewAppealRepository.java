package com.campushub.review.repo;

import com.campushub.review.domain.ReviewAppeal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewAppealRepository extends JpaRepository<ReviewAppeal, Long> {
    List<ReviewAppeal> findByStatus(String status);
}
