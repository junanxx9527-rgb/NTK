package com.campushub.authority.repo;

import com.campushub.authority.domain.AuthorityGrant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuthorityGrantRepository extends JpaRepository<AuthorityGrant, Long> {

    /** 某用户的全部有效授权（一人多授权按并集校验的基础） */
    List<AuthorityGrant> findByGranteeIdAndStatus(Long granteeId, String status);

    /** 某授予者下发的授权（收回时级联失效用） */
    List<AuthorityGrant> findByGrantedBy(Long grantedBy);
}
