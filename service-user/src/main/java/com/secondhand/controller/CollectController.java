package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.CollectService;
import com.secondhand.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/collect")
@Validated
public class CollectController {
    private final CollectService collectService;
    private final CurrentUserResolver currentUserResolver;

    public CollectController(CollectService collectService, CurrentUserResolver currentUserResolver) {
        this.collectService = collectService;
        this.currentUserResolver = currentUserResolver;
    }

    @PostMapping("/goods/{goodsId}")
    public ApiResponse<Boolean> collect(@PathVariable("goodsId") Integer goodsId, HttpSession session, HttpServletRequest request) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(collectService.collect(uid, goodsId));
    }

    @DeleteMapping("/goods/{goodsId}")
    public ApiResponse<Boolean> uncollect(@PathVariable("goodsId") Integer goodsId, HttpSession session, HttpServletRequest request) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(collectService.uncollect(uid, goodsId));
    }

    @GetMapping("/goods/{goodsId}/check")
    public ApiResponse<Boolean> check(@PathVariable("goodsId") Integer goodsId, HttpSession session, HttpServletRequest request) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.success(false);
        return ApiResponse.success(collectService.isCollected(uid, goodsId));
    }

    @GetMapping("/my")
    public ApiResponse<Map<String, Object>> myCollects(HttpSession session,
                                                        HttpServletRequest request,
                                                        @RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                        @RequestParam(value = "size", defaultValue = "10") @Min(1) int size) {
        Integer uid = currentUserResolver.resolve(session, request);
        if (uid == null) return ApiResponse.error(401, "未登录");
        return ApiResponse.success(collectService.listMyCollects(uid, page, size));
    }
}
