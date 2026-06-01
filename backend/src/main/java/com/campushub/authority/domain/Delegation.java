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
 * 委托代发：委托人(principal)把"以其名义发布"的权限临时授予受托人(delegate)。
 * 内容双实名留痕（content_item.on_behalf_of）。
 */
@Entity
@Table(name = "delegation")
@Getter
@Setter
@NoArgsConstructor
public class Delegation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "principal_id", nullable = false)
    private Long principalId;

    @Column(name = "delegate_id", nullable = false)
    private Long delegateId;

    @Column(name = "scope_org_id")
    private Long scopeOrgId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "scope_categories", columnDefinition = "text[]")
    private List<String> scopeCategories;

    /** ACTIVE | REVOKED */
    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;
}
