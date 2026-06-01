package com.campushub.content.repo;

import com.campushub.content.domain.AudienceRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AudienceRuleRepository extends JpaRepository<AudienceRule, Long> {
    List<AudienceRule> findByContentId(Long contentId);
}
