package com.secondhand.service.impl;

import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.entity.Order;
import com.secondhand.entity.User;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.NotificationService;
import com.secondhand.service.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class OrderServiceImpl implements OrderService {
    private final OrderMapper orderMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    public OrderServiceImpl(OrderMapper orderMapper, GoodsMapper goodsMapper,
                           GoodsImageMapper goodsImageMapper, UserMapper userMapper,
                           NotificationService notificationService) {
        this.orderMapper = orderMapper;
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.userMapper = userMapper;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public Map<String, Object> createOrder(Integer buyerId, Integer goodsId, String receiverName,
                                          String receiverPhone, String receiverAddress, String remark) {
        // 检查商品是否存在且状态为在售
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        if (goods.getStatus() != 1) {
            throw new IllegalArgumentException("商品不在售状态，无法购买");
        }
        
        // 检查是否是自己的商品
        if (goods.getUserId().equals(buyerId)) {
            throw new IllegalArgumentException("不能购买自己的商品");
        }

        // 获取商品第一张图片
        List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goodsId);
        String goodsImage = null;
        if (images != null && !images.isEmpty()) {
            goodsImage = images.get(0).getImageUrl();
        }

        // 创建订单
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setBuyerId(buyerId);
        order.setSellerId(goods.getUserId());
        order.setGoodsId(goodsId);
        order.setGoodsTitle(goods.getTitle());
        order.setGoodsPrice(goods.getPrice());
        order.setGoodsImage(goodsImage);
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        order.setOrderStatus((byte) 0); // 待付款
        order.setRemark(remark);

        int result = orderMapper.insert(order);
        if (result <= 0) {
            throw new RuntimeException("创建订单失败");
        }

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", order.getOrderId());
        response.put("orderNo", order.getOrderNo());
        return response;
    }

    @Override
    @Transactional
    public boolean confirmPurchase(Integer orderId, Integer buyerId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() != 0) {
            throw new IllegalArgumentException("订单状态不正确");
        }

        // 更新订单状态为待发货
        int result = orderMapper.updateStatusToPaid(orderId, (byte) 1);
        if (result > 0) {
            // 给卖家发送通知
            notificationService.createNotification(
                order.getSellerId(),
                "order_created",
                "新订单通知",
                String.format("买家已下单购买您的商品《%s》，请及时发货", order.getGoodsTitle()),
                orderId,
                "order",
                String.format("/order/%d", orderId)
            );
        }
        return result > 0;
    }

    @Override
    @Transactional
    public boolean confirmShip(Integer orderId, Integer sellerId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getSellerId().equals(sellerId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() != 1) {
            throw new IllegalArgumentException("订单状态不正确，无法发货");
        }

        // 更新订单状态为已发货
        int result = orderMapper.updateStatusToShipped(orderId, (byte) 2);
        if (result > 0) {
            // 更新商品状态为售罄
            goodsMapper.updateStatus(order.getGoodsId(), (byte) 2, "已售出");
            
            // 给买家发送发货通知
            notificationService.createNotification(
                order.getBuyerId(),
                "order_shipped",
                "商品已发货",
                String.format("您购买的商品《%s》已发货，请确认签收", order.getGoodsTitle()),
                orderId,
                "order",
                String.format("/order/%d", orderId)
            );
            
            return true;
        }
        return false;
    }

    @Override
    @Transactional
    public boolean confirmReceive(Integer orderId, Integer buyerId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() != 2) {
            throw new IllegalArgumentException("订单状态不正确");
        }

        // 更新订单状态为已完成
        int result = orderMapper.updateStatusToCompleted(orderId, (byte) 3);
        return result > 0;
    }
    
    /**
     * 检查订单是否需要评价（已完成且未评价）
     */
    public boolean needsRating(Integer orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || order.getOrderStatus() != 3) {
            return false;
        }
        // 检查是否已评价（通过RatingService检查）
        return true; // 这个方法会在Controller中调用RatingService来检查
    }

    @Override
    @Transactional
    public boolean cancelOrder(Integer orderId, Integer userId, String reason) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() >= 3) {
            throw new IllegalArgumentException("订单已完成或已取消，无法取消");
        }

        // 更新订单状态为已取消
        int result = orderMapper.updateStatusToCancelled(orderId, (byte) 4, reason);
        return result > 0;
    }

    @Override
    public Map<String, Object> getOrderDetail(Integer orderId, Integer userId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new IllegalArgumentException("无权查看此订单");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getOrderId());
        result.put("orderNo", order.getOrderNo());
        result.put("buyerId", order.getBuyerId());
        result.put("sellerId", order.getSellerId());
        result.put("goodsId", order.getGoodsId());
        result.put("goodsTitle", order.getGoodsTitle());
        result.put("goodsPrice", order.getGoodsPrice());
        result.put("goodsImage", order.getGoodsImage());
        result.put("receiverName", order.getReceiverName());
        result.put("receiverPhone", order.getReceiverPhone());
        result.put("receiverAddress", order.getReceiverAddress());
        result.put("orderStatus", order.getOrderStatus());
        result.put("payTime", order.getPayTime());
        result.put("shipTime", order.getShipTime());
        result.put("completeTime", order.getCompleteTime());
        result.put("cancelTime", order.getCancelTime());
        result.put("cancelReason", order.getCancelReason());
        result.put("remark", order.getRemark());
        result.put("createTime", order.getCreateTime());
        result.put("updateTime", order.getUpdateTime());

        // 获取买家和卖家信息
        User buyer = userMapper.selectById(order.getBuyerId());
        User seller = userMapper.selectById(order.getSellerId());
        if (buyer != null) {
            Map<String, Object> buyerInfo = new HashMap<>();
            buyerInfo.put("userId", buyer.getUserId());
            buyerInfo.put("nickname", buyer.getNickname());
            buyerInfo.put("avatarUrl", buyer.getAvatarUrl());
            result.put("buyer", buyerInfo);
        }
        if (seller != null) {
            Map<String, Object> sellerInfo = new HashMap<>();
            sellerInfo.put("userId", seller.getUserId());
            sellerInfo.put("nickname", seller.getNickname());
            sellerInfo.put("avatarUrl", seller.getAvatarUrl());
            result.put("seller", sellerInfo);
        }

        return result;
    }

    @Override
    public List<Map<String, Object>> getBuyerOrders(Integer buyerId) {
        List<Order> orders = orderMapper.selectByBuyerId(buyerId);
        return convertOrdersToMapList(orders);
    }

    @Override
    public List<Map<String, Object>> getSellerOrders(Integer sellerId) {
        List<Order> orders = orderMapper.selectBySellerId(sellerId);
        return convertOrdersToMapList(orders);
    }

    private List<Map<String, Object>> convertOrdersToMapList(List<Order> orders) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Order order : orders) {
            Map<String, Object> map = new HashMap<>();
            map.put("orderId", order.getOrderId());
            map.put("orderNo", order.getOrderNo());
            map.put("buyerId", order.getBuyerId());
            map.put("sellerId", order.getSellerId());
            map.put("goodsId", order.getGoodsId());
            map.put("goodsTitle", order.getGoodsTitle());
            map.put("goodsPrice", order.getGoodsPrice());
            map.put("goodsImage", order.getGoodsImage());
            map.put("orderStatus", order.getOrderStatus());
            map.put("createTime", order.getCreateTime());
            map.put("updateTime", order.getUpdateTime());
            result.add(map);
        }
        return result;
    }

    @Override
    public String generateOrderNo() {
        // 生成订单号：时间戳 + 随机数
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", new Random().nextInt(10000));
        return "ORD" + timestamp + random;
    }
}

