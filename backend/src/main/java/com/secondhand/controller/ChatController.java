package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.service.ChatService;
import jakarta.servlet.http.HttpSession;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatController(ChatService chatService, SimpMessagingTemplate messagingTemplate) {
        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * REST API: 获取或创建聊天会话
     */
    @PostMapping("/session")
    public ApiResponse<Map<String, Object>> getOrCreateSession(
            @RequestParam("otherUserId") Integer otherUserId,
            @RequestParam(value = "goodsId", required = false) Integer goodsId,
            HttpSession session) {
        try {
            Object uidObj = session.getAttribute("USER_ID");
            if (uidObj == null) {
                System.out.println("ChatController.getOrCreateSession: 用户未登录");
                return ApiResponse.error(401, "未登录");
            }
            Integer userId = (Integer) uidObj;
            System.out.println("ChatController.getOrCreateSession: userId=" + userId + ", otherUserId=" + otherUserId + ", goodsId=" + goodsId);
            
            Integer sessionId = chatService.getOrCreateSession(userId, otherUserId, goodsId);
            System.out.println("ChatController.getOrCreateSession: 创建/获取会话ID=" + sessionId);
            Map<String, Object> result = new HashMap<>();
            result.put("sessionId", sessionId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            System.err.println("ChatController.getOrCreateSession 异常: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error(500, "创建会话失败: " + e.getMessage());
        }
    }

    /**
     * REST API: 获取聊天会话列表
     */
    @GetMapping("/sessions")
    public ApiResponse<?> getSessionList(HttpSession session) {
        try {
            Object uidObj = session.getAttribute("USER_ID");
            if (uidObj == null) {
                // 移除日志输出，避免刷屏
                return ApiResponse.error(401, "未登录");
            }
            Integer userId = (Integer) uidObj;
            
            var result = chatService.getSessionList(userId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            System.err.println("ChatController.getSessionList 异常: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error(500, "获取会话列表失败: " + e.getMessage());
        }
    }

    /**
     * REST API: 获取会话消息列表
     */
    @GetMapping("/messages")
    public ApiResponse<?> getMessages(
            @RequestParam("sessionId") Integer sessionId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "50") int size,
            HttpSession session) {
        Object uidObj = session.getAttribute("USER_ID");
        if (uidObj == null) {
            return ApiResponse.error(401, "未登录");
        }
        Integer userId = (Integer) uidObj;
        
        return ApiResponse.success(chatService.getMessages(sessionId, userId, page, size));
    }

    /**
     * REST API: 标记消息为已读
     */
    @PostMapping("/read")
    public ApiResponse<Boolean> markAsRead(
            @RequestParam("sessionId") Integer sessionId,
            HttpSession session) {
        Object uidObj = session.getAttribute("USER_ID");
        if (uidObj == null) {
            return ApiResponse.error(401, "未登录");
        }
        Integer userId = (Integer) uidObj;
        
        boolean result = chatService.markAsRead(sessionId, userId);
        return ApiResponse.success(result);
    }

    /**
     * REST API: 发送消息（HTTP备用方案）
     */
    @PostMapping("/message")
    public ApiResponse<Map<String, Object>> sendMessage(
            @RequestParam("receiverId") Integer receiverId,
            @RequestParam(value = "sessionId", required = false) Integer sessionId,
            @RequestParam("content") String content,
            HttpSession session) {
        try {
            Object uidObj = session.getAttribute("USER_ID");
            if (uidObj == null) {
                return ApiResponse.error(401, "未登录");
            }
            Integer senderId = (Integer) uidObj;
            
            System.out.println("ChatController.sendMessage: senderId=" + senderId + ", receiverId=" + receiverId + ", sessionId=" + sessionId);
            
            // 如果没有sessionId，先获取或创建会话
            Integer actualSessionId = sessionId;
            if (actualSessionId == null) {
                Integer user1Id = Math.min(senderId, receiverId);
                Integer user2Id = Math.max(senderId, receiverId);
                actualSessionId = chatService.getOrCreateSession(user1Id, user2Id, null);
            }
            
            Integer messageId = chatService.sendMessage(senderId, receiverId, content, actualSessionId);
            System.out.println("ChatController.sendMessage: 消息ID=" + messageId + ", sessionId=" + actualSessionId);
            
            // 通过WebSocket推送消息给接收者（如果在线）
            Map<String, Object> wsMessage = new HashMap<>();
            wsMessage.put("messageId", messageId);
            wsMessage.put("sessionId", actualSessionId);
            wsMessage.put("senderId", senderId);
            wsMessage.put("receiverId", receiverId);
            wsMessage.put("content", content);
            wsMessage.put("timestamp", System.currentTimeMillis());
            wsMessage.put("type", "message");
            
            // 发送给接收者
            messagingTemplate.convertAndSendToUser(
                receiverId.toString(),
                "/queue/messages",
                wsMessage
            );
            
            // 也发送给发送者确认
            messagingTemplate.convertAndSendToUser(
                senderId.toString(),
                "/queue/messages",
                wsMessage
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("messageId", messageId);
            result.put("sessionId", actualSessionId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            System.err.println("ChatController.sendMessage 异常: " + e.getMessage());
            e.printStackTrace();
            return ApiResponse.error(500, "发送消息失败: " + e.getMessage());
        }
    }

    /**
     * REST API: 获取未读消息数
     */
    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Object>> getUnreadCount(HttpSession session) {
        Object uidObj = session.getAttribute("USER_ID");
        if (uidObj == null) {
            return ApiResponse.error(401, "未登录");
        }
        Integer userId = (Integer) uidObj;
        
        Long count = chatService.getUnreadCount(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        return ApiResponse.success(result);
    }
}

