package com.campushub.content.web;

import com.campushub.content.domain.ContentItem;
import com.campushub.content.domain.ContentRevision;
import com.campushub.content.dto.PublishRequest;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.content.service.AiSummaryService;
import com.campushub.content.service.ContentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** 发布端：标准化发布、撤回、更正、我的发布。 */
@RestController
@RequestMapping("/api/v1")
public class ContentController {

    private final ContentService contentService;
    private final ContentItemRepository contentRepo;
    private final AiSummaryService aiSummaryService;

    public ContentController(ContentService contentService, ContentItemRepository contentRepo,
                             AiSummaryService aiSummaryService) {
        this.contentService = contentService;
        this.contentRepo = contentRepo;
        this.aiSummaryService = aiSummaryService;
    }

    /** AI 一键总结（结果缓存）。 */
    @PostMapping("/content/{id}/summarize")
    public Map<String, Object> summarize(@PathVariable Long id) {
        return Map.of("summary", aiSummaryService.summarize(id));
    }

    @PostMapping("/content")
    public ContentItem publish(@RequestHeader("X-User-Id") Long userId,
                               @Valid @RequestBody PublishRequest req) {
        return contentService.publish(userId, req);
    }

    @GetMapping("/content/mine")
    public List<ContentItem> mine(@RequestHeader("X-User-Id") Long userId) {
        return contentRepo.findByPublisherIdOrderByCreatedAtDesc(userId);
    }

    @GetMapping("/content/{id}")
    public ContentItem detail(@PathVariable Long id) {
        return contentRepo.findById(id).orElseThrow(() -> new RuntimeException("内容不存在"));
    }

    @PostMapping("/content/{id}/revoke")
    public void revoke(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        contentService.revoke(userId, id);
    }

    @PostMapping("/content/{id}/revisions")
    public ContentRevision correct(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id,
                                   @RequestBody Map<String, Object> body) {
        String newBody = (String) body.get("body");
        OffsetDateTime newTimeAt = body.get("timeAt") == null ? null
                : OffsetDateTime.parse((String) body.get("timeAt"));
        return contentService.correct(userId, id, newBody, newTimeAt);
    }
}
