package com.campushub.urgency.repo;

import com.campushub.urgency.domain.UrgencyQuota;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UrgencyQuotaRepository extends JpaRepository<UrgencyQuota, UrgencyQuota.PK> {
}
