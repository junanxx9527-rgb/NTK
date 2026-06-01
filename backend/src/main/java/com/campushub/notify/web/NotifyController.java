package com.campushub.notify.web;

import com.campushub.notify.domain.NotifyPref;
import com.campushub.notify.service.NotifyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 接收端告警（紧急横幅 + 临期提醒）与打扰偏好。 */
@RestController
@RequestMapping("/api/v1")
public class NotifyController {

    private final NotifyService notifyService;

    public NotifyController(NotifyService notifyService) {
        this.notifyService = notifyService;
    }

    @GetMapping("/alerts")
    public List<Map<String, Object>> alerts(@RequestHeader("X-User-Id") Long userId) {
        return notifyService.alertsFor(userId);
    }

    @PostMapping("/alerts/{contentId}/dismiss")
    public void dismiss(@RequestHeader("X-User-Id") Long userId, @PathVariable Long contentId) {
        notifyService.dismiss(userId, contentId);
    }

    @GetMapping("/me/notify-pref")
    public NotifyPref getPref(@RequestHeader("X-User-Id") Long userId) {
        return notifyService.getPref(userId);
    }

    @PutMapping("/me/notify-pref")
    public NotifyPref savePref(@RequestHeader("X-User-Id") Long userId, @RequestBody NotifyPref pref) {
        return notifyService.savePref(userId, pref);
    }
}
