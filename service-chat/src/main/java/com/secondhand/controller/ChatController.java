package com.secondhand.controller;

import com.secondhand.common.ApiResponse;
import com.secondhand.entity.ChatMessage;
import com.secondhand.service.ChatService;
import com.secondhand.service.CustomerAiReplyService;
import jakarta.servlet.http.HttpSession;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;
    private final CustomerAiReplyService customerAiReplyService;

    public ChatController(ChatService chatService, SimpMessagingTemplate messagingTemplate,
                          CustomerAiReplyService customerAiReplyService) {
        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
        this.customerAiReplyService = customerAiReplyService;
    }

    @PostMapping("/session")
    public ApiResponse<Map<String, Object>> getOrCreateSession(
            @RequestParam("otherUserId") Integer otherUserId,
            @RequestParam(value = "goodsId", required = false) Integer goodsId,
            HttpSession session) {
        try {
            Object uidObj = session.getAttribute("USER_ID");
            if (uidObj == null) {
                return ApiResponse.error(401, "未登录");
            }
            Integer userId = (Integer) uidObj;

            Integer sessionId = chatService.getOrCreateSession(userId, otherUserId, goodsId);
            Map<String, Object> result = new HashMap<>();
            result.put("sessionId", sessionId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "创建会话失败: " + e.getMessage());
        }
    }

    @GetMapping("/sessions")
    public ApiResponse<?> getSessionList(HttpSession session) {
        try {
            Object uidObj = session.getAttribute("USER_ID");
            if (uidObj == null) return ApiResponse.error(401, "未登录");
            Integer userId = (Integer) uidObj;

            List<Map<String, Object>> result = chatService.getSessionList(userId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取会话列表失败: " + e.getMessage());
        }
    }

    @GetMapping("/messages")
    public ApiResponse<?> getMessages(
            @RequestParam("sessionId") Integer sessionId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "50") int size,
            HttpSession session) {
        Object uidObj = session.getAttribute("USER_ID");
        if (uidObj == null) return ApiResponse.error(401, "未登录");
        Integer userId = (Integer) uidObj;

        return ApiResponse.success(chatService.getMessages(sessionId, userId, page, size));
    }

    @PostMapping("/read")
    public ApiResponse<Boolean> markAsRead(
            @RequestParam("sessionId") Integer sessionId,
            HttpSession session) {
        Object uidObj = session.getAttribute("USER_ID");
        if (uidObj == null) return ApiResponse.error(401, "未登录");
        Integer userId = (Integer) uidObj;
        boolean result = chatService.markAsRead(sessionId, userId);
        return ApiResponse.success(result);
    }

    @PostMapping("/message")
    public ApiResponse<Map<String, Object>> sendMessage(
            @RequestParam("receiverId") Integer receiverId,
            @RequestParam(value = "sessionId", required = false) Integer sessionId,
            @RequestParam("content") String content,
            HttpSession session) {
        try {
            Object uidObj = session.getAttribute("USER_ID");
            if (uidObj == null) return ApiResponse.error(401, "未登录");
            Integer senderId = (Integer) uidObj;

            Integer actualSessionId = sessionId;
            if (actualSessionId == null) {
                Integer user1Id = Math.min(senderId, receiverId);
                Integer user2Id = Math.max(senderId, receiverId);
                actualSessionId = chatService.getOrCreateSession(user1Id, user2Id, null);
            }

            ChatMessage sent = chatService.sendMessage(senderId, receiverId, content, actualSessionId);
            Integer messageId = sent.getMessageId();
            actualSessionId = sent.getSessionId();

            Map<String, Object> wsMessage = new HashMap<>();
            wsMessage.put("messageId", messageId);
            wsMessage.put("sessionId", actualSessionId);
            wsMessage.put("senderId", senderId);
            wsMessage.put("receiverId", receiverId);
            wsMessage.put("content", content);
            wsMessage.put("timestamp", System.currentTimeMillis());
            wsMessage.put("type", "message");

            messagingTemplate.convertAndSendToUser(
                    receiverId.toString(),
                    "/queue/messages",
                    wsMessage
            );

            messagingTemplate.convertAndSendToUser(
                    senderId.toString(),
                    "/queue/messages",
                    wsMessage
            );

            customerAiReplyService.scheduleReplyAfterUserMessage(actualSessionId, senderId, receiverId);

            Map<String, Object> result = new HashMap<>();
            result.put("messageId", messageId);
            result.put("sessionId", actualSessionId);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "发送消息失败: " + e.getMessage());
        }
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Object>> getUnreadCount(HttpSession session) {
        Object uidObj = session.getAttribute("USER_ID");
        if (uidObj == null) return ApiResponse.error(401, "未登录");
        Integer userId = (Integer) uidObj;

        Long count = chatService.getUnreadCount(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        return ApiResponse.success(result);
    }
}

