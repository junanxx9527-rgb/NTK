package com.campushub.identity.repo;

import com.campushub.identity.domain.TagDispute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TagDisputeRepository extends JpaRepository<TagDispute, Long> {
    List<TagDispute> findByStatus(String status);
    List<TagDispute> findByUserId(Long userId);
}
