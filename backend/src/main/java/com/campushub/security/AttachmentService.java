package com.campushub.security;

import com.campushub.common.audit.AuditService;
import com.campushub.common.error.DomainException;
import com.campushub.content.domain.Attachment;
import com.campushub.content.repo.AttachmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 附件安全管线：类型白名单 + 病毒/恶意文件扫描（桩）。未 CLEAN 不随内容发布。
 */
@Service
public class AttachmentService {

    private static final Set<String> ALLOWED_EXT = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "png", "jpg", "jpeg", "zip");

    private final AttachmentRepository attachmentRepo;
    private final AuditService audit;

    public AttachmentService(AttachmentRepository attachmentRepo, AuditService audit) {
        this.attachmentRepo = attachmentRepo;
        this.audit = audit;
    }

    @Transactional
    public Attachment register(Long actorId, Long contentId, String fileName, String objectKey,
                               String mime, Long sizeBytes) {
        String ext = ext(fileName);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new DomainException("不允许的附件类型：" + ext);
        }
        Attachment a = new Attachment();
        a.setContentId(contentId);
        a.setFileName(fileName);
        a.setObjectKey(objectKey);
        a.setMime(mime);
        a.setSizeBytes(sizeBytes);
        a.setScanStatus(scan(fileName));
        a = attachmentRepo.save(a);
        if (!"CLEAN".equals(a.getScanStatus())) {
            audit.log(actorId, "ATTACHMENT_BLOCKED", "CONTENT", contentId,
                    Map.of("file", fileName, "scan", a.getScanStatus()));
        }
        return a;
    }

    public List<Attachment> list(Long contentId) {
        return attachmentRepo.findByContentId(contentId);
    }

    /** 桩扫描：真实环境对接杀毒引擎。文件名含 virus/恶意 视为感染。 */
    private String scan(String fileName) {
        String f = fileName.toLowerCase();
        return (f.contains("virus") || fileName.contains("恶意")) ? "INFECTED" : "CLEAN";
    }

    private String ext(String fileName) {
        int i = fileName.lastIndexOf('.');
        return i < 0 ? "" : fileName.substring(i + 1).toLowerCase();
    }
}
