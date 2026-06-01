package com.campushub.identity.service;

import com.campushub.common.error.DomainException;
import com.campushub.identity.domain.OrgNode;
import com.campushub.identity.repo.OrgNodeRepository;
import org.springframework.stereotype.Service;

/**
 * 组织树范围运算：基于 ltree 物化路径判定包含关系（子集律的基础）。
 */
@Service
public class OrgService {

    private final OrgNodeRepository repo;

    public OrgService(OrgNodeRepository repo) {
        this.repo = repo;
    }

    public OrgNode get(Long id) {
        return repo.findById(id).orElseThrow(() -> new DomainException("组织节点不存在: " + id));
    }

    /** child 是否落在 ancestor 子树内（含自身）。用 ltree 路径前缀判定。 */
    public boolean isWithin(Long childOrgId, Long ancestorOrgId) {
        if (childOrgId == null || ancestorOrgId == null) return false;
        if (childOrgId.equals(ancestorOrgId)) return true;
        String childPath = get(childOrgId).getPath();
        String ancPath = get(ancestorOrgId).getPath();
        return childPath.equals(ancPath) || childPath.startsWith(ancPath + ".");
    }
}
