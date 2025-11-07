package com.secondhand.service;

import java.util.List;
import java.util.Map;

public interface OrderService {
    /**
     * 创建订单
     */
    Map<String, Object> createOrder(Integer buyerId, Integer goodsId, String receiverName, 
                                    String receiverPhone, String receiverAddress, String remark);
    
    /**
     * 确认购买（更新订单状态为待发货）
     */
    boolean confirmPurchase(Integer orderId, Integer buyerId);
    
    /**
     * 确认发货（更新订单状态为已发货，商品状态为售罄）
     */
    boolean confirmShip(Integer orderId, Integer sellerId);
    
    /**
     * 确认收货（更新订单状态为已完成）
     */
    boolean confirmReceive(Integer orderId, Integer buyerId);
    
    /**
     * 取消订单
     */
    boolean cancelOrder(Integer orderId, Integer userId, String reason);
    
    /**
     * 获取订单详情
     */
    Map<String, Object> getOrderDetail(Integer orderId, Integer userId);
    
    /**
     * 获取买家的订单列表
     */
    List<Map<String, Object>> getBuyerOrders(Integer buyerId);
    
    /**
     * 获取卖家的订单列表
     */
    List<Map<String, Object>> getSellerOrders(Integer sellerId);
    
    /**
     * 生成订单号
     */
    String generateOrderNo();
}

