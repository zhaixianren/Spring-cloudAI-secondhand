package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.RatingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rating")
public class RatingController {
    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    /**
     * 创建评价
     */
    @PostMapping("/create")
    public ApiResponse<Map<String, Object>> createRating(
            @RequestParam("orderId") Integer orderId,
            @RequestParam("rating") Integer rating,
            @RequestParam(value = "comment", required = false) String comment,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            Map<String, Object> result = ratingService.createRating(orderId, (Integer) userId, rating, comment);
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "创建评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取订单的评价
     */
    @GetMapping("/order/{orderId}")
    public ApiResponse<Map<String, Object>> getRatingByOrderId(@PathVariable("orderId") Integer orderId) {
        try {
            Map<String, Object> result = ratingService.getRatingByOrderId(orderId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取商品的评价列表
     */
    @GetMapping("/goods/{goodsId}")
    public ApiResponse<List<Map<String, Object>>> getRatingsByGoodsId(@PathVariable("goodsId") Integer goodsId) {
        try {
            List<Map<String, Object>> ratings = ratingService.getRatingsByGoodsId(goodsId);
            return ApiResponse.success(ratings);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取评价列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取卖家的平均评分
     */
    @GetMapping("/seller/{sellerId}/average")
    public ApiResponse<Map<String, Object>> getAverageRatingBySellerId(@PathVariable("sellerId") Integer sellerId) {
        try {
            Double averageRating = ratingService.getAverageRatingBySellerId(sellerId);
            String creditLevel = ratingService.calculateCreditLevel(averageRating);
            
            Map<String, Object> result = new java.util.HashMap<>();
            result.put("averageRating", averageRating);
            result.put("creditLevel", creditLevel);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取平均评分失败: " + e.getMessage());
        }
    }
}

