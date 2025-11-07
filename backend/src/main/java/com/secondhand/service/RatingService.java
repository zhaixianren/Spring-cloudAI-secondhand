package com.secondhand.service;

import java.util.List;
import java.util.Map;

public interface RatingService {
    /**
     * 创建评价
     */
    Map<String, Object> createRating(Integer orderId, Integer buyerId, Integer rating, String comment);
    
    /**
     * 获取订单的评价
     */
    Map<String, Object> getRatingByOrderId(Integer orderId);
    
    /**
     * 获取商品的评价列表
     */
    List<Map<String, Object>> getRatingsByGoodsId(Integer goodsId);
    
    /**
     * 获取卖家的平均评分
     */
    Double getAverageRatingBySellerId(Integer sellerId);
    
    /**
     * 自动评价：为超过1天未评价的订单自动生成5星好评
     */
    void autoRateOrders();
    
    /**
     * 根据平均评分计算信用等级
     * @param averageRating 平均评分（1-5）
     * @return 信用等级：极好、好、一般
     */
    String calculateCreditLevel(Double averageRating);
}

