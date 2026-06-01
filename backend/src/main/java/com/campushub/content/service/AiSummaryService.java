package com.campushub.content.service;

import com.campushub.common.error.DomainException;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * AI 一键总结：结果缓存在 content_item.ai_summary，重复调用直接命中缓存（避免重复计费/延迟）。
 * 当前为桩实现；真实环境替换 generate() 为大模型 API 调用（输入 title+body+附件抽取文本）。
 */
@Service
public class AiSummaryService {

    private final ContentItemRepository contentRepo;

    public AiSummaryService(ContentItemRepository contentRepo) {
        this.contentRepo = contentRepo;
    }

    @Transactional
    public String summarize(Long contentId) {
        ContentItem c = contentRepo.findById(contentId)
                .orElseThrow(() -> new DomainException("内容不存在"));
        if (c.getAiSummary() != null && !c.getAiSummary().isBlank()) {
            return c.getAiSummary();   // 缓存命中
        }
        String summary = generate(c);
        c.setAiSummary(summary);
        contentRepo.save(c);
        return summary;
    }

    /** 桩：截取要点。生产替换为大模型 API。 */
    private String generate(ContentItem c) {
        String body = c.getBody() == null ? "" : c.getBody().strip();
        String core = body.length() > 60 ? body.substring(0, 60) + "…" : body;
        return "【AI摘要】" + c.getTitle() + "：" + core;
    }
}
