package com.secondhand.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.secondhand.dto.rating.CreateRatingResponse;
import com.secondhand.dto.rating.RatingDetailResponse;
import com.secondhand.dto.rating.RatingSummaryResponse;
import com.secondhand.dto.rating.SellerAverageRatingResponse;
import com.secondhand.entity.GoodsRating;
import com.secondhand.entity.Order;
import com.secondhand.mapper.GoodsRatingMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.service.RatingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RatingServiceImpl extends ServiceImpl<GoodsRatingMapper, GoodsRating> implements RatingService {

    private final OrderMapper orderMapper;

    public RatingServiceImpl(OrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    @Override
    @Transactional
    public CreateRatingResponse createRating(Integer orderId, Integer buyerId, Integer rating, String comment) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new IllegalArgumentException("订单不存在");
        if (!order.getBuyerId().equals(buyerId)) throw new IllegalArgumentException("无权评价此订单");
        if (order.getOrderStatus() != 3) throw new IllegalArgumentException("订单未完成，无法评价");

        GoodsRating existing = getBaseMapper().selectByOrderId(orderId);
        if (existing != null) throw new IllegalArgumentException("该订单已评价");

        if (rating < 1 || rating > 5) throw new IllegalArgumentException("评分必须在1-5星之间");

        GoodsRating goodsRating = new GoodsRating();
        goodsRating.setOrderId(orderId);
        goodsRating.setGoodsId(order.getGoodsId());
        goodsRating.setBuyerId(buyerId);
        goodsRating.setSellerId(order.getSellerId());
        goodsRating.setRating(rating);
        goodsRating.setComment(comment);
        goodsRating.setIsAuto(0);

        if (!save(goodsRating)) throw new RuntimeException("创建评价失败");

        return new CreateRatingResponse(goodsRating.getRatingId(), goodsRating.getRating(), goodsRating.getComment());
    }

    @Override
    public RatingDetailResponse getRatingByOrderId(Integer orderId) {
        GoodsRating rating = getBaseMapper().selectByOrderId(orderId);
        if (rating == null) return null;

        RatingDetailResponse result = new RatingDetailResponse();
        result.setRatingId(rating.getRatingId());
        result.setOrderId(rating.getOrderId());
        result.setGoodsId(rating.getGoodsId());
        result.setBuyerId(rating.getBuyerId());
        result.setSellerId(rating.getSellerId());
        result.setRating(rating.getRating());
        result.setComment(rating.getComment());
        result.setIsAuto(rating.getIsAuto() != null && rating.getIsAuto() == 1);
        result.setCreateTime(rating.getCreateTime());
        return result;
    }

    @Override
    public List<RatingSummaryResponse> getRatingsByGoodsId(Integer goodsId) {
        List<GoodsRating> ratings = getBaseMapper().selectByGoodsId(goodsId);
        List<RatingSummaryResponse> result = new ArrayList<>();
        if (ratings == null) return result;

        for (GoodsRating rating : ratings) {
            RatingSummaryResponse row = new RatingSummaryResponse();
            row.setRatingId(rating.getRatingId());
            row.setRating(rating.getRating());
            row.setComment(rating.getComment());
            row.setIsAuto(rating.getIsAuto() != null && rating.getIsAuto() == 1);
            row.setCreateTime(rating.getCreateTime());
            result.add(row);
        }
        return result;
    }

    @Override
    public Double getAverageRatingBySellerId(Integer sellerId) {
        return getBaseMapper().getAverageRatingBySellerId(sellerId);
    }

    @Override
    public SellerAverageRatingResponse getSellerAverageRating(Integer sellerId) {
        Double avg = getAverageRatingBySellerId(sellerId);
        return new SellerAverageRatingResponse(avg, calculateCreditLevel(avg));
    }

    @Override
    @Transactional
    public void autoRateOrders() {
        List<Integer> orderIds = getBaseMapper().selectOrdersNeedingAutoRating();
        if (orderIds == null) return;

        for (Integer orderId : orderIds) {
            Order order = orderMapper.selectById(orderId);
            if (order == null || order.getOrderStatus() != 3) continue;

            GoodsRating existing = getBaseMapper().selectByOrderId(orderId);
            if (existing != null) continue;

            GoodsRating rating = new GoodsRating();
            rating.setOrderId(orderId);
            rating.setGoodsId(order.getGoodsId());
            rating.setBuyerId(order.getBuyerId());
            rating.setSellerId(order.getSellerId());
            rating.setRating(5);
            rating.setComment("系统自动好评");
            rating.setIsAuto(1);

            save(rating);
        }
    }

    @Scheduled(cron = "0 0 3 * * *")
    public void scheduledAutoRate() {
        autoRateOrders();
    }

    @Override
    public String calculateCreditLevel(Double averageRating) {
        if (averageRating == null) return "好";
        if (averageRating >= 4.0) return "极好";
        if (averageRating >= 3.0) return "好";
        return "一般";
    }
}
