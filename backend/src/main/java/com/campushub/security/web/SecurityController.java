package com.campushub.security.web;
import com.campushub.auth.CurrentUser;

import com.campushub.common.audit.AuditLog;
import com.campushub.common.audit.AuditLogRepository;
import com.campushub.content.domain.Attachment;
import com.campushub.security.AttachmentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 附件上传（含安全扫描）与审计查询。 */
@RestController
@RequestMapping("/api/v1")
public class SecurityController {

    private final AttachmentService attachmentService;
    private final AuditLogRepository auditRepo;

    public SecurityController(AttachmentService attachmentService, AuditLogRepository auditRepo) {
        this.attachmentService = attachmentService;
        this.auditRepo = auditRepo;
    }

    /** 登记附件（含扫描）。body: fileName, objectKey, mime, sizeBytes */
    @PostMapping("/content/{id}/attachments")
    public Attachment upload(@CurrentUser Long userId, @PathVariable Long id,
                             @RequestBody Map<String, Object> body) {
        return attachmentService.register(userId, id,
                (String) body.get("fileName"), (String) body.getOrDefault("objectKey", "obj/" + System.nanoTime()),
                (String) body.get("mime"),
                body.get("sizeBytes") == null ? null : Long.valueOf(body.get("sizeBytes").toString()));
    }

    @GetMapping("/content/{id}/attachments")
    public List<Attachment> list(@PathVariable Long id) {
        return attachmentService.list(id);
    }

    /** 审计查询：按目标对象回溯操作链（实名可追溯）。 */
    @GetMapping("/audit")
    public List<AuditLog> audit(@RequestParam String targetType, @RequestParam Long targetId) {
        return auditRepo.findByTargetTypeAndTargetId(targetType, targetId);
    }
}
