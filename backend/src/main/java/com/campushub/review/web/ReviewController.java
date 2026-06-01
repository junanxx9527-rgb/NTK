package com.campushub.review.web;

import com.campushub.review.domain.ReviewTask;
import com.campushub.review.service.ReviewService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 审核队列：待我审核、通过、退回。 */
@RestController
@RequestMapping("/api/v1")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/reviews/pending")
    public List<ReviewTask> pending(@RequestHeader("X-User-Id") Long userId) {
        return reviewService.pendingFor(userId);
    }

    @PostMapping("/reviews/{taskId}/approve")
    public void approve(@RequestHeader("X-User-Id") Long userId, @PathVariable Long taskId) {
        reviewService.approve(userId, taskId);
    }

    @PostMapping("/reviews/{taskId}/reject")
    public void reject(@RequestHeader("X-User-Id") Long userId, @PathVariable Long taskId,
                       @RequestBody(required = false) Map<String, String> body) {
        reviewService.reject(userId, taskId, body == null ? null : body.get("comment"));
    }
}
