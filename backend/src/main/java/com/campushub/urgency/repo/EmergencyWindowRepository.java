package com.campushub.urgency.repo;

import com.campushub.urgency.domain.EmergencyWindow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface EmergencyWindowRepository extends JpaRepository<EmergencyWindow, Long> {
    /** 某时刻该组织是否处于应急期 */
    List<EmergencyWindow> findByScopeOrgIdAndStartAtBeforeAndEndAtAfter(
            Long scopeOrgId, OffsetDateTime now1, OffsetDateTime now2);
}
