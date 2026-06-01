package com.campushub.identity.repo;

import com.campushub.identity.domain.OrgNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrgNodeRepository extends JpaRepository<OrgNode, Long> {

    List<OrgNode> findByType(String type);

    /** 取某节点子树内的全部节点（含自身），用 ltree 的 <@ 包含判定 */
    @Query(value = "SELECT * FROM org_node WHERE path <@ CAST(:ancestorPath AS ltree)",
           nativeQuery = true)
    List<OrgNode> findSubtree(@Param("ancestorPath") String ancestorPath);
}
