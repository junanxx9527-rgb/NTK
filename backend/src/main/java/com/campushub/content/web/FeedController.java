package com.campushub.content.web;

import com.campushub.audience.service.AudienceMatchService;
import com.campushub.content.domain.ContentItem;
import com.campushub.content.service.TeachingFeedService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 接收端信息流（受众匹配后的可见内容）。M7 将扩展为完整栏目/子栏/搜索体验。
 */
@RestController
@RequestMapping("/api/v1")
public class FeedController {

    private final AudienceMatchService audienceMatchService;
    private final TeachingFeedService teachingFeedService;

    public FeedController(AudienceMatchService audienceMatchService, TeachingFeedService teachingFeedService) {
        this.audienceMatchService = audienceMatchService;
        this.teachingFeedService = teachingFeedService;
    }

    /** 按栏目（category 省略=全部）拉取当前用户可见内容，已按紧急度排序。 */
    @GetMapping("/feed")
    public List<ContentItem> feed(@RequestHeader("X-User-Id") Long userId,
                                  @RequestParam(required = false) String category) {
        return audienceMatchService.visibleFor(userId, category);
    }

    /** 教学栏：按选课分「科目+老师」子栏。 */
    @GetMapping("/feed/teaching")
    public List<Map<String, Object>> teaching(@RequestHeader("X-User-Id") Long userId,
                                              @RequestParam(defaultValue = "2026S") String term) {
        return teachingFeedService.teachingColumns(userId, term);
    }

    /** 公务栏：仅教职工角色可见的公务类内容。 */
    @GetMapping("/feed/staff")
    public List<ContentItem> staff(@RequestHeader("X-User-Id") Long userId) {
        return audienceMatchService.visibleFor(userId, "公务");
    }
}
