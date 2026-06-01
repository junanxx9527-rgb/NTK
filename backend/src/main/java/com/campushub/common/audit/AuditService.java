package com.campushub.common.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

/**
 * 全程审计：发布/审核/撤回/更正/分封/委托/紧急/申诉均落痕，实名可追溯。
 */
@Service
public class AuditService {

    private final AuditLogRepository repo;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository repo, ObjectMapper objectMapper) {
        this.repo = repo;
        this.objectMapper = objectMapper;
    }

    public void log(Long actorId, String action, String targetType, Long targetId, Object detail) {
        AuditLog l = new AuditLog();
        l.setActorId(actorId);
        l.setAction(action);
        l.setTargetType(targetType);
        l.setTargetId(targetId);
        l.setDetail(toJson(detail));
        l.setTraceId(String.valueOf(MDC.get("traceId")));
        repo.save(l);
    }

    private String toJson(Object detail) {
        if (detail == null) return null;
        try {
            return objectMapper.writeValueAsString(detail);
        } catch (Exception e) {
            return "{\"_raw\":\"" + detail + "\"}";
        }
    }
}
