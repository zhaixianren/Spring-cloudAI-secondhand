package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.OrderService;
import com.secondhand.service.RatingService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/order")
public class OrderController {
    private final OrderService orderService;
    private final RatingService ratingService;

    public OrderController(OrderService orderService, RatingService ratingService) {
        this.orderService = orderService;
        this.ratingService = ratingService;
    }
    
    /**
     * 检查订单是否已评价
     */
    @GetMapping("/{orderId}/rating")
    public ApiResponse<Map<String, Object>> checkRating(@PathVariable("orderId") Integer orderId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }
        
        try {
            Map<String, Object> rating = ratingService.getRatingByOrderId(orderId);
            Map<String, Object> result = new HashMap<>();
            result.put("hasRating", rating != null);
            result.put("rating", rating);
            return ApiResponse.success(result);
        } catch (Exception e) {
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
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            Map<String, Object> result = orderService.createOrder(
                    (Integer) userId, goodsId, receiverName, receiverPhone, receiverAddress, remark);
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "创建订单失败: " + e.getMessage());
        }
    }

    /**
     * 确认购买（更新订单状态为待发货）
     */
    @PostMapping("/confirm-purchase")
    public ApiResponse<String> confirmPurchase(@RequestParam("orderId") Integer orderId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.confirmPurchase(orderId, (Integer) userId);
            if (success) {
                return ApiResponse.success("下单成功");
            } else {
                return ApiResponse.error(500, "确认购买失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "确认购买失败: " + e.getMessage());
        }
    }

    /**
     * 确认发货（更新订单状态为已发货，商品状态为售罄）
     */
    @PostMapping("/confirm-ship")
    public ApiResponse<String> confirmShip(@RequestParam("orderId") Integer orderId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.confirmShip(orderId, (Integer) userId);
            if (success) {
                return ApiResponse.success("发货成功");
            } else {
                return ApiResponse.error(500, "发货失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "发货失败: " + e.getMessage());
        }
    }

    /**
     * 确认收货（更新订单状态为已完成）
     */
    @PostMapping("/confirm-receive")
    public ApiResponse<Map<String, Object>> confirmReceive(@RequestParam("orderId") Integer orderId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.confirmReceive(orderId, (Integer) userId);
            if (success) {
                Map<String, Object> result = new HashMap<>();
                result.put("message", "确认收货成功");
                result.put("orderId", orderId);
                result.put("needsRating", true); // 标记需要评价
                return ApiResponse.success(result);
            } else {
                return ApiResponse.error(500, "确认收货失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "确认收货失败: " + e.getMessage());
        }
    }

    /**
     * 取消订单
     */
    @PostMapping("/cancel")
    public ApiResponse<String> cancelOrder(
            @RequestParam("orderId") Integer orderId,
            @RequestParam(value = "reason", required = false) String reason,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = orderService.cancelOrder(orderId, (Integer) userId, reason);
            if (success) {
                return ApiResponse.success("取消订单成功");
            } else {
                return ApiResponse.error(500, "取消订单失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "取消订单失败: " + e.getMessage());
        }
    }

    /**
     * 获取订单详情
     */
    @GetMapping("/{orderId}")
    public ApiResponse<Map<String, Object>> getOrderDetail(@PathVariable("orderId") Integer orderId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            Map<String, Object> result = orderService.getOrderDetail(orderId, (Integer) userId);
            return ApiResponse.success(result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "获取订单详情失败: " + e.getMessage());
        }
    }

    /**
     * 获取买家的订单列表
     */
    @GetMapping("/buyer/list")
    public ApiResponse<List<Map<String, Object>>> getBuyerOrders(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            List<Map<String, Object>> orders = orderService.getBuyerOrders((Integer) userId);
            return ApiResponse.success(orders);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取订单列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取卖家的订单列表
     */
    @GetMapping("/seller/list")
    public ApiResponse<List<Map<String, Object>>> getSellerOrders(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            List<Map<String, Object>> orders = orderService.getSellerOrders((Integer) userId);
            return ApiResponse.success(orders);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取订单列表失败: " + e.getMessage());
        }
    }
}

