package com.campushub.receipt.service;

import com.campushub.common.error.DomainException;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.receipt.domain.Receipt;
import com.campushub.receipt.repo.ReceiptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 回执：LIGHT 进栏点确认 / STRONG 详情勾选"已阅知悉"。
 * 内容标 STRONG 时，轻确认不足以满足。
 */
@Service
public class ReceiptService {

    private final ReceiptRepository receiptRepo;
    private final ContentItemRepository contentRepo;

    public ReceiptService(ReceiptRepository receiptRepo, ContentItemRepository contentRepo) {
        this.receiptRepo = receiptRepo;
        this.contentRepo = contentRepo;
    }

    @Transactional
    public void confirm(Long userId, Long contentId, String level) {
        ContentItem c = contentRepo.findById(contentId)
                .orElseThrow(() -> new DomainException("内容不存在"));
        if ("NONE".equals(c.getReceiptLevel())) {
            throw new DomainException("该内容无需回执");
        }
        if ("STRONG".equals(c.getReceiptLevel()) && !"STRONG".equals(level)) {
            throw new DomainException("该内容要求强确认：需打开详情并勾选「我已阅读并知悉」");
        }
        Receipt r = new Receipt();
        r.setContentId(contentId);
        r.setUserId(userId);
        r.setLevel(level);
        receiptRepo.save(r);
    }

    /** 回执统计：已确认人数。 */
    public long confirmedCount(Long contentId) {
        return receiptRepo.countByContentId(contentId);
    }
}
