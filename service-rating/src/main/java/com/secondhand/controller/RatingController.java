package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.dto.rating.CreateRatingRequest;
import com.secondhand.dto.rating.CreateRatingResponse;
import com.secondhand.dto.rating.RatingDetailResponse;
import com.secondhand.dto.rating.RatingSummaryResponse;
import com.secondhand.dto.rating.SellerAverageRatingResponse;
import com.secondhand.service.RatingService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rating")
public class RatingController {
    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @PostMapping("/create")
    public ApiResponse<CreateRatingResponse> createRating(@RequestBody @Valid CreateRatingRequest request, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            CreateRatingResponse result = ratingService.createRating(
                    request.getOrderId(),
                    (Integer) userId,
                    request.getRating(),
                    request.getComment()
            );
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "创建评价失败: " + e.getMessage());
        }
    }

    @GetMapping("/order/{orderId}")
    public ApiResponse<RatingDetailResponse> getRatingByOrderId(@PathVariable("orderId") Integer orderId) {
        try {
            return ApiResponse.success(ratingService.getRatingByOrderId(orderId));
        } catch (Exception e) {
            return ApiResponse.error(500, "获取评价失败: " + e.getMessage());
        }
    }

    @GetMapping("/goods/{goodsId}")
    public ApiResponse<List<RatingSummaryResponse>> getRatingsByGoodsId(@PathVariable("goodsId") Integer goodsId) {
        try {
            return ApiResponse.success(ratingService.getRatingsByGoodsId(goodsId));
        } catch (Exception e) {
            return ApiResponse.error(500, "获取评价列表失败: " + e.getMessage());
        }
    }

    @GetMapping("/seller/{sellerId}/average")
    public ApiResponse<SellerAverageRatingResponse> getAverageRatingBySellerId(@PathVariable("sellerId") Integer sellerId) {
        try {
            return ApiResponse.success(ratingService.getSellerAverageRating(sellerId));
        } catch (Exception e) {
            return ApiResponse.error(500, "获取平均评分失败: " + e.getMessage());
        }
    }
}
