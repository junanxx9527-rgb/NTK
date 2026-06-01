package com.campushub.search.web;

import com.campushub.content.domain.ContentItem;
import com.campushub.search.domain.Bookmark;
import com.campushub.search.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 召回工具：搜索 / 历史 / 收藏（非推荐流）。 */
@RestController
@RequestMapping("/api/v1")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public List<ContentItem> search(@RequestHeader("X-User-Id") Long userId, @RequestParam String q) {
        return searchService.search(userId, q);
    }

    @GetMapping("/history")
    public List<ContentItem> history(@RequestHeader("X-User-Id") Long userId) {
        return searchService.history(userId);
    }

    @GetMapping("/bookmarks")
    public List<Bookmark> bookmarks(@RequestHeader("X-User-Id") Long userId) {
        return searchService.bookmarks(userId);
    }

    @PostMapping("/bookmarks")
    public void add(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Long> body) {
        searchService.addBookmark(userId, body.get("contentId"));
    }

    @DeleteMapping("/bookmarks/{contentId}")
    public void remove(@RequestHeader("X-User-Id") Long userId, @PathVariable Long contentId) {
        searchService.removeBookmark(userId, contentId);
    }
}
