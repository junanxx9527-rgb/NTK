package com.campushub.authority.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 分封授权：权限 = 层级分封出来的授权。
 * 受三不变量约束：子集律 / 审核生效律 / 可收回律（见 AuthorityService）。
 */
@Entity
@Table(name = "authority_grant")
@Getter
@Setter
@NoArgsConstructor
public class AuthorityGrant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "grantee_id", nullable = false)
    private Long granteeId;

    /** 1校长 2院长 3老师/辅导员 4班干部 */
    @Column(nullable = false)
    private Short level;

    @Column(name = "scope_org_id", nullable = false)
    private Long scopeOrgId;

    /** 可发布类别，TEXT[] ←→ List<String> 的映射范式 */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "scope_categories", columnDefinition = "text[]", nullable = false)
    private List<String> scopeCategories;

    @Column(name = "granted_by")
    private Long grantedBy;

    /** PENDING | ACTIVE | REVOKED */
    @Column(nullable = false)
    private String status = "PENDING";

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "revoked_at")
    private OffsetDateTime revokedAt;
}
