package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.NotificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notification")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * 获取用户的通知列表
     */
    @GetMapping("/list")
    public ApiResponse<Map<String, Object>> getNotifications(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            List<Map<String, Object>> notifications = notificationService.getUserNotifications((Integer) userId, page, size);
            Long unreadCount = notificationService.getUnreadCount((Integer) userId);

            Map<String, Object> result = new HashMap<>();
            result.put("notifications", notifications);
            result.put("unreadCount", unreadCount);
            result.put("page", page);
            result.put("size", size);

            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取通知列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            Long count = notificationService.getUnreadCount((Integer) userId);
            return ApiResponse.success(count);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取未读数量失败: " + e.getMessage());
        }
    }

    /**
     * 标记通知为已读
     */
    @PostMapping("/read")
    public ApiResponse<String> markAsRead(@RequestParam("notificationId") Integer notificationId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = notificationService.markAsRead(notificationId, (Integer) userId);
            if (success) {
                return ApiResponse.success("标记已读成功");
            } else {
                return ApiResponse.error(400, "标记已读失败");
            }
        } catch (Exception e) {
            return ApiResponse.error(500, "标记已读失败: " + e.getMessage());
        }
    }

    /**
     * 标记所有通知为已读
     */
    @PostMapping("/read-all")
    public ApiResponse<String> markAllAsRead(HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = notificationService.markAllAsRead((Integer) userId);
            if (success) {
                return ApiResponse.success("全部标记已读成功");
            } else {
                return ApiResponse.error(500, "标记已读失败");
            }
        } catch (Exception e) {
            return ApiResponse.error(500, "标记已读失败: " + e.getMessage());
        }
    }

    /**
     * 删除通知
     */
    @PostMapping("/delete")
    public ApiResponse<String> deleteNotification(@RequestParam("notificationId") Integer notificationId, HttpSession session) {
        Object userId = session.getAttribute("USER_ID");
        if (userId == null) {
            return ApiResponse.error(401, "未登录");
        }

        try {
            boolean success = notificationService.deleteNotification(notificationId, (Integer) userId);
            if (success) {
                return ApiResponse.success("删除通知成功");
            } else {
                return ApiResponse.error(400, "删除通知失败");
            }
        } catch (Exception e) {
            return ApiResponse.error(500, "删除通知失败: " + e.getMessage());
        }
    }

    /**
     * 创建通知：给其它服务（如 order）调用。
     * 注意：这里使用 receiver 的 userId 作为通知接收者，不依赖 session 用户。
     */
    @PostMapping("/create")
    public ApiResponse<String> createNotification(
            @RequestParam("userId") Integer userId,
            @RequestParam("type") String type,
            @RequestParam("title") String title,
            @RequestParam("content") String content,
            @RequestParam(value = "relatedId", required = false) Integer relatedId,
            @RequestParam(value = "relatedType", required = false) String relatedType,
            @RequestParam(value = "actionUrl", required = false) String actionUrl) {
        try {
            notificationService.createNotification(userId, type, title, content, relatedId, relatedType, actionUrl);
            return ApiResponse.success("创建通知成功");
        } catch (Exception e) {
            return ApiResponse.error(500, "创建通知失败: " + e.getMessage());
        }
    }
}

