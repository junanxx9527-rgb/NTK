package com.campushub.content.repo;

import com.campushub.content.domain.ContentRevision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContentRevisionRepository extends JpaRepository<ContentRevision, Long> {
    List<ContentRevision> findByContentIdOrderByVersionDesc(Long contentId);
}
