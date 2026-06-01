package com.campushub.content.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 附件：必过安全管线（病毒/恶意文件扫描），未 CLEAN 不随内容发布。
 */
@Entity
@Table(name = "attachment")
@Getter
@Setter
@NoArgsConstructor
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "content_id", nullable = false)
    private Long contentId;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    private String mime;

    /** PENDING | CLEAN | INFECTED | REJECTED */
    @Column(name = "scan_status", nullable = false)
    private String scanStatus = "PENDING";
}
