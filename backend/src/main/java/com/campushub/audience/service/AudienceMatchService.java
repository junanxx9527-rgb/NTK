package com.campushub.audience.service;

import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 受众匹配引擎：决定"谁能看到这条"。三维规则（组织/身份/选课）的查询期过滤。
 * 是整套产品"精准"的本体，读路径下沉到一条 SQL（见 ContentItemRepository.findVisibleForUser）。
 */
@Service
public class AudienceMatchService {

    private final ContentItemRepository contentRepo;

    public AudienceMatchService(ContentItemRepository contentRepo) {
        this.contentRepo = contentRepo;
    }

    /** 某用户在某栏目（category 为 null 即全部）可见的已发布内容，按紧急度排序。 */
    public List<ContentItem> visibleFor(Long userId, String category) {
        return contentRepo.findVisibleForUser(userId, category);
    }
}
