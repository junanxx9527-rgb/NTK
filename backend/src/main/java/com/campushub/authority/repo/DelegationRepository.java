package com.campushub.authority.repo;

import com.campushub.authority.domain.Delegation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DelegationRepository extends JpaRepository<Delegation, Long> {
    List<Delegation> findByDelegateIdAndStatus(Long delegateId, String status);
}
