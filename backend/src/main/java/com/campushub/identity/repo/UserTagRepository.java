package com.campushub.identity.repo;

import com.campushub.identity.domain.UserTag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserTagRepository extends JpaRepository<UserTag, UserTag.PK> {
    List<UserTag> findByUserId(Long userId);
}
