package com.campushub.urgency.repo;

import com.campushub.urgency.domain.UrgencyFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UrgencyFeedbackRepository extends JpaRepository<UrgencyFeedback, UrgencyFeedback.PK> {
    /** 某内容收到的独立反馈用户数（防刷：按独立用户数而非次数计） */
    long countByContentId(Long contentId);
}
