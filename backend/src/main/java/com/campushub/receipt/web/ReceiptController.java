package com.campushub.receipt.web;
import com.campushub.auth.CurrentUser;

import com.campushub.receipt.service.ReceiptService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 回执确认。 */
@RestController
@RequestMapping("/api/v1")
public class ReceiptController {

    private final ReceiptService receiptService;

    public ReceiptController(ReceiptService receiptService) {
        this.receiptService = receiptService;
    }

    /** 确认收到。body: {level: LIGHT|STRONG} */
    @PostMapping("/content/{id}/receipt")
    public void confirm(@CurrentUser Long userId, @PathVariable Long id,
                        @RequestBody Map<String, String> body) {
        receiptService.confirm(userId, id, body.getOrDefault("level", "LIGHT"));
    }

    @GetMapping("/content/{id}/receipt/stats")
    public Map<String, Object> stats(@PathVariable Long id) {
        return Map.of("confirmed", receiptService.confirmedCount(id));
    }
}
