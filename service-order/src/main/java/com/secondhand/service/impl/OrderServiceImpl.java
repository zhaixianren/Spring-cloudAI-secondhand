package com.secondhand.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.secondhand.dto.OrderDetailResponse;
import com.secondhand.dto.OrderListItemResponse;
import com.secondhand.entity.Goods;
import com.secondhand.entity.GoodsImage;
import com.secondhand.entity.Order;
import com.secondhand.entity.User;
import com.secondhand.client.NotificationFeignClient;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.mapper.GoodsMapper;
import com.secondhand.mapper.OrderMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.OrderCouponService;
import com.secondhand.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
@Slf4j
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final UserMapper userMapper;
    private final OrderCouponService orderCouponService;

    @Autowired(required = false)
    private NotificationFeignClient notificationFeignClient;

    public OrderServiceImpl(GoodsMapper goodsMapper,
                             GoodsImageMapper goodsImageMapper, UserMapper userMapper,
                             OrderCouponService orderCouponService) {
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.userMapper = userMapper;
        this.orderCouponService = orderCouponService;
    }

    @Override
    @Transactional
    public Map<String, Object> createOrder(Integer buyerId, Integer goodsId, String receiverName,
                                             String receiverPhone, String receiverAddress, String remark) {
        Order active = getBaseMapper().selectActiveByBuyerAndGoods(buyerId, goodsId);
        if (active != null) {
            throw new IllegalArgumentException(
                    "您对该商品已有进行中的订单（订单号 " + active.getOrderNo() + "），请勿重复下单，请到「我的订单」继续支付或等待卖家发货。");
        }

        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        if (goods.getStatus() != 1) {
            throw new IllegalArgumentException("商品不在售状态，无法购买");
        }

        if (goods.getUserId().equals(buyerId)) {
            throw new IllegalArgumentException("不能购买自己的商品");
        }

        // 先原子“抢占”商品：只有在售(1)才能改为下架(3)，防止并发下单产生多个订单。
        int lockResult = goodsMapper.updateStatusIfCurrent(goodsId, (byte) 1, (byte) 3, "买家已下单，待卖家发货");
        if (lockResult <= 0) {
            throw new IllegalArgumentException("商品已被其他买家下单或已下架，请刷新后重试");
        }

        List<GoodsImage> images = goodsImageMapper.selectByGoodsId(goodsId);
        String goodsImage = null;
        if (images != null && !images.isEmpty()) {
            goodsImage = images.get(0).getImageUrl();
        }

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setBuyerId(buyerId);
        order.setSellerId(goods.getUserId());
        order.setGoodsId(goodsId);
        order.setGoodsTitle(goods.getTitle());
        BigDecimal finalPrice = goods.getPrice();
        boolean couponApplied = orderCouponService.canApplyDiscount(buyerId);
        if (couponApplied) {
            finalPrice = goods.getPrice().multiply(new BigDecimal("0.9")).setScale(2, RoundingMode.HALF_UP);
        }
        order.setGoodsPrice(finalPrice);
        order.setGoodsImage(goodsImage);
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        order.setOrderStatus(0);
        order.setRemark(remark);

        if (!save(order)) {
            throw new RuntimeException("创建订单失败");
        }
        if (couponApplied) {
            orderCouponService.markUsed(buyerId, order.getOrderId());
        }

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", order.getOrderId());
        response.put("orderNo", order.getOrderNo());
        response.put("couponApplied", couponApplied);
        response.put("originalPrice", goods.getPrice());
        response.put("finalPrice", finalPrice);
        return response;
    }

    @Override
    @Transactional
    public boolean confirmPurchase(Integer orderId, Integer buyerId) {
        Order order = getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() != 0) {
            throw new IllegalArgumentException("订单状态不正确");
        }

        int result = getBaseMapper().updateStatusToPaid(orderId, (byte) 1);
        if (result > 0) {
            pushNotificationSafe(
                    order.getSellerId(),
                    "order_created",
                    "新订单通知",
                    String.format("买家已下单购买您的商品《%s》，请进入订单页点击「确认发货」。", order.getGoodsTitle()),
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
        Order order = getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getSellerId().equals(sellerId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() != 1) {
            throw new IllegalArgumentException("订单状态不正确，无法发货");
        }

        int result = getBaseMapper().updateStatusToShipped(orderId, (byte) 2);
        if (result > 0) {
            goodsMapper.updateStatus(order.getGoodsId(), (byte) 2, "已售出");

            pushNotificationSafe(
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
        Order order = getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() != 2) {
            throw new IllegalArgumentException("订单状态不正确");
        }

        int result = getBaseMapper().updateStatusToCompleted(orderId, (byte) 3);
        return result > 0;
    }

    @Override
    @Transactional
    public boolean cancelOrder(Integer orderId, Integer userId, String reason) {
        Order order = getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new IllegalArgumentException("无权操作此订单");
        }
        if (order.getOrderStatus() >= 3) {
            throw new IllegalArgumentException("订单已完成或已取消，无法取消");
        }

        int result = getBaseMapper().updateStatusToCancelled(orderId, (byte) 4, reason);
        if (result > 0 && order.getOrderStatus() <= 1) {
            // 取消未发货订单后重新上架，允许再次购买。
            goodsMapper.updateStatus(order.getGoodsId(), (byte) 1, "订单已取消，自动重新上架");
        }
        return result > 0;
    }

    @Override
    public OrderDetailResponse getOrderDetail(Integer orderId, Integer userId) {
        Order order = getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new IllegalArgumentException("无权查看此订单");
        }

        OrderDetailResponse result = new OrderDetailResponse();
        result.setOrderId(order.getOrderId());
        result.setOrderNo(order.getOrderNo());
        result.setBuyerId(order.getBuyerId());
        result.setSellerId(order.getSellerId());
        result.setGoodsId(order.getGoodsId());
        result.setGoodsTitle(order.getGoodsTitle());
        result.setGoodsPrice(order.getGoodsPrice());
        result.setGoodsImage(order.getGoodsImage());
        result.setReceiverName(order.getReceiverName());
        result.setReceiverPhone(order.getReceiverPhone());
        result.setReceiverAddress(order.getReceiverAddress());
        result.setOrderStatus(order.getOrderStatus());
        result.setPayTime(order.getPayTime());
        result.setShipTime(order.getShipTime());
        result.setCompleteTime(order.getCompleteTime());
        result.setCancelTime(order.getCancelTime());
        result.setCancelReason(order.getCancelReason());
        result.setRemark(order.getRemark());
        result.setCreateTime(order.getCreateTime());
        result.setUpdateTime(order.getUpdateTime());

        User buyer = userMapper.selectById(order.getBuyerId());
        User seller = userMapper.selectById(order.getSellerId());

        if (buyer != null) {
            OrderDetailResponse.UserInfo buyerInfo = new OrderDetailResponse.UserInfo();
            buyerInfo.setUserId(buyer.getUserId());
            buyerInfo.setNickname(buyer.getNickname());
            buyerInfo.setAvatarUrl(buyer.getAvatarUrl());
            result.setBuyer(buyerInfo);
        }
        if (seller != null) {
            OrderDetailResponse.UserInfo sellerInfo = new OrderDetailResponse.UserInfo();
            sellerInfo.setUserId(seller.getUserId());
            sellerInfo.setNickname(seller.getNickname());
            sellerInfo.setAvatarUrl(seller.getAvatarUrl());
            result.setSeller(sellerInfo);
        }

        return result;
    }

    @Override
    public List<OrderListItemResponse> getBuyerOrders(Integer buyerId) {
        List<Order> orders = getBaseMapper().selectByBuyerId(buyerId);
        return convertOrdersToListItems(orders);
    }

    @Override
    public List<OrderListItemResponse> getSellerOrders(Integer sellerId) {
        List<Order> orders = getBaseMapper().selectBySellerId(sellerId);
        return convertOrdersToListItems(orders);
    }

    private List<OrderListItemResponse> convertOrdersToListItems(List<Order> orders) {
        List<OrderListItemResponse> result = new ArrayList<>();
        for (Order order : orders) {
            OrderListItemResponse item = new OrderListItemResponse();
            item.setOrderId(order.getOrderId());
            item.setOrderNo(order.getOrderNo());
            item.setBuyerId(order.getBuyerId());
            item.setSellerId(order.getSellerId());
            item.setGoodsId(order.getGoodsId());
            item.setGoodsTitle(order.getGoodsTitle());
            item.setGoodsPrice(order.getGoodsPrice());
            item.setGoodsImage(order.getGoodsImage());
            item.setOrderStatus(order.getOrderStatus());
            item.setStatus(order.getOrderStatus());
            item.setCreateTime(order.getCreateTime());
            item.setUpdateTime(order.getUpdateTime());
            result.add(item);
        }
        return result;
    }

    /** 通知失败不影响订单主流程，避免 Feign/通知服务异常导致事务回滚。 */
    private void pushNotificationSafe(Integer userId, String type, String title, String content,
                                      Integer relatedId, String relatedType, String actionUrl) {
        if (notificationFeignClient == null) {
            return;
        }
        try {
            notificationFeignClient.createNotification(userId, type, title, content, relatedId, relatedType, actionUrl);
        } catch (Exception e) {
            log.warn("推送通知失败（订单已更新） userId={}, type={}, err={}", userId, type, e.getMessage());
        }
    }

    @Override
    public String generateOrderNo() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", new Random().nextInt(10000));
        return "ORD" + timestamp + random;
    }
}

