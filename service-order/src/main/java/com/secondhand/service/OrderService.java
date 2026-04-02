package com.secondhand.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.secondhand.dto.OrderDetailResponse;
import com.secondhand.dto.OrderListItemResponse;
import com.secondhand.entity.Order;

import java.util.List;
import java.util.Map;

public interface OrderService extends IService<Order> {
    Map<String, Object> createOrder(Integer buyerId, Integer goodsId, String receiverName,
                                      String receiverPhone, String receiverAddress, String remark);

    boolean confirmPurchase(Integer orderId, Integer buyerId);

    boolean confirmShip(Integer orderId, Integer sellerId);

    boolean confirmReceive(Integer orderId, Integer buyerId);

    boolean cancelOrder(Integer orderId, Integer userId, String reason);

    OrderDetailResponse getOrderDetail(Integer orderId, Integer userId);

    List<OrderListItemResponse> getBuyerOrders(Integer buyerId);

    List<OrderListItemResponse> getSellerOrders(Integer sellerId);

    String generateOrderNo();
}

