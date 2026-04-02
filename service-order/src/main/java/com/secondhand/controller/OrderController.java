package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.dto.OrderDetailResponse;
import com.secondhand.dto.OrderListItemResponse;
import com.secondhand.dto.rating.RatingDetailResponse;
import com.secondhand.service.OrderCouponService;
import com.secondhand.service.OrderService;
import com.secondhand.service.RatingService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/order")
@Slf4j
public class OrderController {
    private final OrderService orderService;
    private final OrderCouponService orderCouponService;
    private final RatingService ratingService;

    public OrderController(OrderService orderService, OrderCouponService orderCouponService,
                           @Autowired(required = false) RatingService ratingService) {
        this.orderService = orderService;
        this.orderCouponService = orderCouponService;
        this.ratingService = ratingService;
    }

    /** 抢优惠券：总量100，每个用户仅可领取1张。 */
    @PostMapping("/coupon/claim")
    public ApiResponse<Map<String, Object>> claimCoupon(HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        int claim = orderCouponService.claim(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("stock", orderCouponService.stock());
        data.put("claimed", orderCouponService.claimed(userId));
        data.put("used", orderCouponService.used(userId));
        if (claim == 1) {
            return ApiResponse.success("抢券成功", data);
        }
        if (claim == -1) {
            return ApiResponse.error(400, "您已领取过优惠券");
        }
        if (claim == 0) {
            return ApiResponse.error(400, "优惠券已抢完");
        }
        return ApiResponse.error(500, "抢券失败，请稍后重试");
    }

    /** 查询当前用户优惠券状态。 */
    @GetMapping("/coupon/me")
    public ApiResponse<Map<String, Object>> myCoupon(HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("stock", orderCouponService.stock());
        data.put("claimed", orderCouponService.claimed(userId));
        data.put("used", orderCouponService.used(userId));
        data.put("discountRate", "0.9");
        return ApiResponse.success(data);
    }

    /**
     * 检查订单是否已评价
     */
    @GetMapping("/{orderId}/rating")
    public ApiResponse<Map<String, Object>> checkRating(@PathVariable("orderId") Integer orderId, HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        if (ratingService == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("hasRating", false);
            result.put("rating", null);
            return ApiResponse.success(result);
        }

        try {
            RatingDetailResponse rating = ratingService.getRatingByOrderId(orderId);
            Map<String, Object> result = new HashMap<>();
            result.put("hasRating", rating != null);
            result.put("rating", rating);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("checkRating failed, orderId={}", orderId, e);
            return ApiResponse.error(500, "检查评价失败: " + e.getMessage());
        }
    }

    /**
     * 创建订单
     */
    @PostMapping("/create")
    public ApiResponse<Map<String, Object>> createOrder(
            @RequestParam("goodsId") Integer goodsId,
            @RequestParam("receiverName") String receiverName,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam(value = "remark", required = false) String remark,
            HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            Map<String, Object> result = orderService.createOrder(
                    userId, goodsId, receiverName, receiverPhone, receiverAddress, remark);
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.error("createOrder integrity violation, buyerId={}, goodsId={}", userId, goodsId, e);
            String msg = e.getMostSpecificCause() != null ? e.getMostSpecificCause().getMessage() : e.getMessage();
            if (msg != null && msg.contains("order_ibfk")) {
                return ApiResponse.error(500,
                        "订单库外键限制：order 表的 buyer_id/seller_id（或 goods_id）引用了本库表，与用户库/商品库分离冲突。请在 MySQL 中执行 scripts/mysql-secondhand_db_order-drop-order-user-fks.sql（含 order_ibfk_1、order_ibfk_2）；若仍报错，用 SHOW CREATE TABLE `order` 删除剩余 REFERENCES 本库的外键。");
            }
            return ApiResponse.error(500, "创建订单失败: " + msg);
        } catch (Exception e) {
            log.error("createOrder failed, buyerId={}, goodsId={}", userId, goodsId, e);
            return ApiResponse.error(500, "创建订单失败: " + e.getMessage());
        }
    }

    /**
     * 确认购买（更新订单状态为待发货）
     */
    @PostMapping("/confirm-purchase")
    public ApiResponse<String> confirmPurchase(@RequestParam("orderId") Integer orderId, HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.confirmPurchase(orderId, userId);
            return success ? ApiResponse.success("下单成功") : ApiResponse.error(500, "确认购买失败");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("confirmPurchase failed, orderId={}, buyerId={}", orderId, userId, e);
            return ApiResponse.error(500, "确认购买失败: " + e.getMessage());
        }
    }

    /**
     * 确认发货（更新订单状态为已发货，商品状态为售罄）
     */
    @PostMapping("/confirm-ship")
    public ApiResponse<String> confirmShip(@RequestParam("orderId") Integer orderId, HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.confirmShip(orderId, userId);
            return success ? ApiResponse.success("发货成功") : ApiResponse.error(500, "发货失败");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("confirmShip failed, orderId={}, sellerId={}", orderId, userId, e);
            return ApiResponse.error(500, "发货失败: " + e.getMessage());
        }
    }

    /**
     * 确认收货（更新订单状态为已完成）
     */
    @PostMapping("/confirm-receive")
    public ApiResponse<Map<String, Object>> confirmReceive(@RequestParam("orderId") Integer orderId, HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.confirmReceive(orderId, userId);
            if (success) {
                Map<String, Object> result = new HashMap<>();
                result.put("message", "确认收货成功");
                result.put("orderId", orderId);
                result.put("needsRating", true);
                return ApiResponse.success(result);
            } else {
                return ApiResponse.error(500, "确认收货失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("confirmReceive failed, orderId={}, buyerId={}", orderId, userId, e);
            return ApiResponse.error(500, "确认收货失败: " + e.getMessage());
        }
    }

    @PostMapping("/cancel")
    public ApiResponse<String> cancelOrder(
            @RequestParam("orderId") Integer orderId,
            @RequestParam(value = "reason", required = false) String reason,
            HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.cancelOrder(orderId, userId, reason);
            return success ? ApiResponse.success("取消订单成功") : ApiResponse.error(500, "取消订单失败");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("cancelOrder failed, orderId={}, userId={}", orderId, userId, e);
            return ApiResponse.error(500, "取消订单失败: " + e.getMessage());
        }
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderDetailResponse> getOrderDetail(@PathVariable("orderId") Integer orderId, HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            return ApiResponse.success(orderService.getOrderDetail(orderId, userId));
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("getOrderDetail failed, orderId={}, userId={}", orderId, userId, e);
            return ApiResponse.error(500, "获取订单详情失败: " + e.getMessage());
        }
    }

    @GetMapping("/buyer/list")
    public ApiResponse<List<OrderListItemResponse>> getBuyerOrders(HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            return ApiResponse.success(orderService.getBuyerOrders(userId));
        } catch (Exception e) {
            log.error("getBuyerOrders failed, buyerId={}", userId, e);
            return ApiResponse.error(500, "获取订单列表失败: " + e.getMessage());
        }
    }

    @GetMapping("/seller/list")
    public ApiResponse<List<OrderListItemResponse>> getSellerOrders(HttpSession session) {
        Integer userId = sessionUserId(session);
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            return ApiResponse.success(orderService.getSellerOrders(userId));
        } catch (Exception e) {
            log.error("getSellerOrders failed, sellerId={}", userId, e);
            return ApiResponse.error(500, "获取订单列表失败: " + e.getMessage());
        }
    }

    private static Integer sessionUserId(HttpSession session) {
        if (session == null) return null;
        Object uid = session.getAttribute("USER_ID");
        if (uid instanceof Integer) return (Integer) uid;
        if (uid instanceof Number) return ((Number) uid).intValue();
        if (uid instanceof String s && !s.isBlank()) {
            try {
                return Integer.valueOf(s.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

}

