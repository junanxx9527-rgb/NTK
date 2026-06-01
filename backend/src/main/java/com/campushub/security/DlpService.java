package com.campushub.security;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 内容 DLP：敏感信息检测（身份证 / 银行卡 / 批量手机号）。
 * 命中 → 发布前警告；高敏感（身份证）→ 升级为前置审。
 */
@Service
public class DlpService {

    private static final Pattern ID_CARD = Pattern.compile("\\b\\d{17}[\\dXx]\\b");
    private static final Pattern BANK_CARD = Pattern.compile("\\b\\d{16,19}\\b");
    private static final Pattern PHONE = Pattern.compile("\\b1[3-9]\\d{9}\\b");

    public record Finding(List<String> hits, boolean highSensitive) {}

    public Finding scan(String text) {
        List<String> hits = new ArrayList<>();
        boolean high = false;
        if (text == null) return new Finding(hits, false);

        long idCount = ID_CARD.matcher(text).results().count();
        if (idCount > 0) { hits.add("身份证号×" + idCount); high = true; }

        long phoneCount = PHONE.matcher(text).results().count();
        if (phoneCount >= 3) { hits.add("批量手机号×" + phoneCount); }

        // 银行卡：排除已被识别为身份证的串，粗略提示
        long bankCount = BANK_CARD.matcher(text).results().count();
        if (bankCount > 0 && idCount == 0) { hits.add("疑似银行卡×" + bankCount); }

        return new Finding(hits, high);
    }
}
