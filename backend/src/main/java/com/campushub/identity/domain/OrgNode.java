package com.campushub.identity.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;

/**
 * 组织树节点：学校/学院/班级/组/虚拟节点统一一棵树。
 * path 为 ltree 物化路径，用于 O(1) 判定"是否在某范围子树内"。
 */
@Entity
@Table(name = "org_node")
@Getter
@Setter
@NoArgsConstructor
public class OrgNode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** SCHOOL | COLLEGE | CLASS | GROUP | VIRTUAL */
    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String name;

    @Column(name = "parent_id")
    private Long parentId;

    /** ltree 路径，如 1.4.16；写入时显式 cast 为 ltree */
    @Column(columnDefinition = "ltree", nullable = false)
    @ColumnTransformer(write = "?::ltree")
    private String path;
}
