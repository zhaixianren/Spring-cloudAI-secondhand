package com.secondhand.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.secondhand.dto.rating.CreateRatingResponse;
import com.secondhand.dto.rating.RatingDetailResponse;
import com.secondhand.dto.rating.RatingSummaryResponse;
import com.secondhand.dto.rating.SellerAverageRatingResponse;
import com.secondhand.entity.GoodsRating;

import java.util.List;

/**
 * 评价服务；继承 {@link IService} 便于对 {@link GoodsRating} 使用 {@code save}/{@code getById} 等。
 */
public interface RatingService extends IService<GoodsRating> {
    CreateRatingResponse createRating(Integer orderId, Integer buyerId, Integer rating, String comment);

    RatingDetailResponse getRatingByOrderId(Integer orderId);

    List<RatingSummaryResponse> getRatingsByGoodsId(Integer goodsId);

    Double getAverageRatingBySellerId(Integer sellerId);

    SellerAverageRatingResponse getSellerAverageRating(Integer sellerId);

    void autoRateOrders();

    String calculateCreditLevel(Double averageRating);
}
