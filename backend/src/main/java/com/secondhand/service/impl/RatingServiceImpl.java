package com.secondhand.service.impl;

import com.secondhand.entity.GoodsRating;
import com.secondhand.entity.Order;
import com.secondhand.mapper.GoodsRatingMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.service.RatingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RatingServiceImpl implements RatingService {
    private final GoodsRatingMapper ratingMapper;
    private final OrderMapper orderMapper;

    public RatingServiceImpl(GoodsRatingMapper ratingMapper, OrderMapper orderMapper) {
        this.ratingMapper = ratingMapper;
        this.orderMapper = orderMapper;
    }

    @Override
    @Transactional
    public Map<String, Object> createRating(Integer orderId, Integer buyerId, Integer rating, String comment) {
        // 检查订单是否存在且属于该买家
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new IllegalArgumentException("无权评价此订单");
        }
        if (order.getOrderStatus() != 3) {
            throw new IllegalArgumentException("订单未完成，无法评价");
        }
        
        // 检查是否已经评价过
        GoodsRating existing = ratingMapper.selectByOrderId(orderId);
        if (existing != null) {
            throw new IllegalArgumentException("该订单已评价");
        }
        
        // 验证评分范围
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("评分必须在1-5星之间");
        }
        
        // 创建评价
        GoodsRating goodsRating = new GoodsRating();
        goodsRating.setOrderId(orderId);
        goodsRating.setGoodsId(order.getGoodsId());
        goodsRating.setBuyerId(buyerId);
        goodsRating.setSellerId(order.getSellerId());
        goodsRating.setRating(rating.byteValue());
        goodsRating.setComment(comment);
        goodsRating.setIsAuto((byte) 0); // 手动评价
        
        int result = ratingMapper.insert(goodsRating);
        if (result <= 0) {
            throw new RuntimeException("创建评价失败");
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("ratingId", goodsRating.getRatingId());
        response.put("rating", goodsRating.getRating());
        response.put("comment", goodsRating.getComment());
        return response;
    }

    @Override
    public Map<String, Object> getRatingByOrderId(Integer orderId) {
        GoodsRating rating = ratingMapper.selectByOrderId(orderId);
        if (rating == null) {
            return null;
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("ratingId", rating.getRatingId());
        result.put("orderId", rating.getOrderId());
        result.put("goodsId", rating.getGoodsId());
        result.put("buyerId", rating.getBuyerId());
        result.put("sellerId", rating.getSellerId());
        result.put("rating", rating.getRating());
        result.put("comment", rating.getComment());
        result.put("isAuto", rating.getIsAuto() != null && rating.getIsAuto() == 1);
        result.put("createTime", rating.getCreateTime());
        return result;
    }

    @Override
    public List<Map<String, Object>> getRatingsByGoodsId(Integer goodsId) {
        List<GoodsRating> ratings = ratingMapper.selectByGoodsId(goodsId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (GoodsRating rating : ratings) {
            Map<String, Object> map = new HashMap<>();
            map.put("ratingId", rating.getRatingId());
            map.put("rating", rating.getRating());
            map.put("comment", rating.getComment());
            map.put("isAuto", rating.getIsAuto() != null && rating.getIsAuto() == 1);
            map.put("createTime", rating.getCreateTime());
            result.add(map);
        }
        return result;
    }

    @Override
    public Double getAverageRatingBySellerId(Integer sellerId) {
        return ratingMapper.getAverageRatingBySellerId(sellerId);
    }

    @Override
    @Transactional
    public void autoRateOrders() {
        // 获取需要自动评价的订单ID列表
        List<Integer> orderIds = ratingMapper.selectOrdersNeedingAutoRating();
        
        for (Integer orderId : orderIds) {
            Order order = orderMapper.selectById(orderId);
            if (order == null || order.getOrderStatus() != 3) {
                continue;
            }
            
            // 检查是否已经评价过
            GoodsRating existing = ratingMapper.selectByOrderId(orderId);
            if (existing != null) {
                continue;
            }
            
            // 创建自动评价（5星好评）
            GoodsRating rating = new GoodsRating();
            rating.setOrderId(orderId);
            rating.setGoodsId(order.getGoodsId());
            rating.setBuyerId(order.getBuyerId());
            rating.setSellerId(order.getSellerId());
            rating.setRating((byte) 5);
            rating.setComment("系统自动好评");
            rating.setIsAuto((byte) 1); // 自动评价
            
            ratingMapper.insert(rating);
        }
    }
    
    /**
     * 定时任务：每天凌晨3点执行自动评价
     */
    @Scheduled(cron = "0 0 3 * * *")
    public void scheduledAutoRate() {
        autoRateOrders();
    }

    @Override
    public String calculateCreditLevel(Double averageRating) {
        if (averageRating == null) {
            return "好"; // 默认评级
        }
        
        if (averageRating >= 4.0) {
            return "极好";
        } else if (averageRating >= 3.0) {
            return "好";
        } else {
            return "一般";
        }
    }
}

