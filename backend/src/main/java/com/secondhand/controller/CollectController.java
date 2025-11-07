package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.CollectService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 收藏控制器：收藏/取消收藏商品，查询收藏列表。
 */
@RestController
@RequestMapping("/api/collect")
@Validated
public class CollectController {
    private final CollectService collectService;

    public CollectController(CollectService collectService) {
        this.collectService = collectService;
    }

    /** 收藏商品。 */
    @PostMapping("/goods/{goodsId}")
    public ApiResponse<Boolean> collect(@PathVariable("goodsId") Integer goodsId, HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) return ApiResponse.error(401, "未登录");
        boolean ok = collectService.collect((Integer) uid, goodsId);
        return ApiResponse.success(ok);
    }

    /** 取消收藏。 */
    @DeleteMapping("/goods/{goodsId}")
    public ApiResponse<Boolean> uncollect(@PathVariable("goodsId") Integer goodsId, HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) return ApiResponse.error(401, "未登录");
        boolean ok = collectService.uncollect((Integer) uid, goodsId);
        return ApiResponse.success(ok);
    }

    /** 检查是否已收藏。 */
    @GetMapping("/goods/{goodsId}/check")
    public ApiResponse<Boolean> check(@PathVariable("goodsId") Integer goodsId, HttpSession session) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) return ApiResponse.success(false);
        boolean collected = collectService.isCollected((Integer) uid, goodsId);
        return ApiResponse.success(collected);
    }

    /** 分页获取我的收藏列表。 */
    @GetMapping("/my")
    public ApiResponse<Map<String, Object>> myCollects(HttpSession session,
                                                       @RequestParam(value = "page", defaultValue = "1") @Min(1) int page,
                                                       @RequestParam(value = "size", defaultValue = "10") @Min(1) int size) {
        Object uid = session.getAttribute("USER_ID");
        if (uid == null) return ApiResponse.error(401, "未登录");
        Map<String, Object> data = collectService.listMyCollects((Integer) uid, page, size);
        return ApiResponse.success(data);
    }
}





