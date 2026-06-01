package com.campushub.search.service;

import com.campushub.audience.service.AudienceMatchService;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.repo.ContentItemRepository;
import com.campushub.search.domain.Bookmark;
import com.campushub.search.repo.BookmarkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 接收端召回工具：搜索 / 历史 / 收藏。明确——召回，非推荐流，无"猜你喜欢"。
 */
@Service
public class SearchService {

    private final ContentItemRepository contentRepo;
    private final AudienceMatchService audienceMatch;
    private final BookmarkRepository bookmarkRepo;

    public SearchService(ContentItemRepository contentRepo, AudienceMatchService audienceMatch,
                         BookmarkRepository bookmarkRepo) {
        this.contentRepo = contentRepo;
        this.audienceMatch = audienceMatch;
        this.bookmarkRepo = bookmarkRepo;
    }

    /** 在用户可见范围内全文检索。 */
    public List<ContentItem> search(Long userId, String q) {
        if (q == null || q.isBlank()) return List.of();
        return contentRepo.searchVisible(userId, q.strip());
    }

    /** 历史：该用户可见的全部内容（按紧急度+时间，召回用）。 */
    public List<ContentItem> history(Long userId) {
        return audienceMatch.visibleFor(userId, null);
    }

    @Transactional
    public void addBookmark(Long userId, Long contentId) {
        Bookmark b = new Bookmark();
        b.setUserId(userId);
        b.setContentId(contentId);
        bookmarkRepo.save(b);
    }

    @Transactional
    public void removeBookmark(Long userId, Long contentId) {
        Bookmark.PK pk = new Bookmark.PK();
        pk.setUserId(userId);
        pk.setContentId(contentId);
        bookmarkRepo.deleteById(pk);
    }

    public List<Bookmark> bookmarks(Long userId) {
        return bookmarkRepo.findByUserId(userId);
    }
}
