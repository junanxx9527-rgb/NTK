package com.campushub.notify.repo;

import com.campushub.notify.domain.NotifyPref;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotifyPrefRepository extends JpaRepository<NotifyPref, Long> {
}
