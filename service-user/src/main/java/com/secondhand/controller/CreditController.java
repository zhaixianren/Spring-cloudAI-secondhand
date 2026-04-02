package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.entity.CreditLog;
import com.secondhand.mapper.CreditLogMapper;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/credit")
public class CreditController {

    private final CreditLogMapper creditLogMapper;

    public CreditController(CreditLogMapper creditLogMapper) {
        this.creditLogMapper = creditLogMapper;
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(HttpSession session) {
        Integer userId = sessionUserId(session.getAttribute("USER_ID"));
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        return ApiResponse.success(defaultCredit(userId));
    }

    @GetMapping("/me/logs")
    public ApiResponse<Map<String, Object>> myLogs(HttpSession session,
                                                   @RequestParam(value = "page", defaultValue = "1") int page,
                                                   @RequestParam(value = "size", defaultValue = "10") int size) {
        Integer userId = sessionUserId(session.getAttribute("USER_ID"));
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        int offset = (page - 1) * size;
        try {
            List<CreditLog> records = creditLogMapper.selectByUserId(userId, offset, size);
            Long total = creditLogMapper.countByUserId(userId);
            long totalVal = total == null ? 0L : total;
            long pages = size <= 0 ? 0 : (totalVal + size - 1) / size;
            Map<String, Object> data = new HashMap<>();
            data.put("records", records);
            data.put("total", totalVal);
            data.put("size", size);
            data.put("current", page);
            data.put("pages", pages);
            return ApiResponse.success(data);
        } catch (Exception e) {
            Map<String, Object> data = new HashMap<>();
            data.put("records", List.of());
            data.put("total", 0);
            data.put("size", size);
            data.put("current", page);
            data.put("pages", 0);
            return ApiResponse.success(data);
        }
    }

    @PostMapping("/recompute")
    public ApiResponse<Void> recompute() {
        return ApiResponse.success(null);
    }

    @GetMapping("/user/{userId}")
    public ApiResponse<Map<String, Object>> user(@PathVariable("userId") Integer userId) {
        if (userId == null) {
            return ApiResponse.error(400, "userId 不能为空");
        }
        return ApiResponse.success(defaultCredit(userId));
    }

    private Map<String, Object> defaultCredit(Integer userId) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("creditScore", (byte) 80);
        data.put("completionRate", BigDecimal.ZERO);
        data.put("disputeRate", BigDecimal.ZERO);
        data.put("creditLevel", "一般");
        data.put("averageRating", 0.0d);
        data.put("lastUpdateTime", null);
        return data;
    }

    /**
     * Session / JWT 里 userId 可能是 Integer 或 Long，避免强转 Integer 导致 500。
     */
    private static Integer sessionUserId(Object uid) {
        if (uid == null) {
            return null;
        }
        if (uid instanceof Integer) {
            return (Integer) uid;
        }
        if (uid instanceof Long) {
            long v = (Long) uid;
            if (v > Integer.MAX_VALUE || v < Integer.MIN_VALUE) {
                return null;
            }
            return (int) v;
        }
        if (uid instanceof Number) {
            return ((Number) uid).intValue();
        }
        if (uid instanceof String s && !s.isBlank()) {
            try {
                return Integer.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
