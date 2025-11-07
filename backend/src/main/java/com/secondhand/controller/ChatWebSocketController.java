package com.secondhand.controller;

import com.secondhand.service.ChatService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.HashMap;
import java.util.Map;

@Controller
public class ChatWebSocketController {
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatWebSocketController(ChatService chatService, SimpMessagingTemplate messagingTemplate) {
        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * WebSocket消息处理：发送消息
     */
    @MessageMapping("/chat/send")
    public void sendMessage(@Payload Map<String, Object> payload) {
        Integer senderId = (Integer) payload.get("senderId");
        Integer receiverId = (Integer) payload.get("receiverId");
        Integer sessionId = (Integer) payload.get("sessionId");
        String content = (String) payload.get("content");
        
        if (senderId == null || receiverId == null || content == null || content.trim().isEmpty()) {
            return;
        }
        
        // 发送消息到数据库
        Integer messageId = chatService.sendMessage(senderId, receiverId, content, sessionId);
        
        // 构建返回消息
        Map<String, Object> response = new HashMap<>();
        response.put("messageId", messageId);
        response.put("sessionId", sessionId);
        response.put("senderId", senderId);
        response.put("receiverId", receiverId);
        response.put("content", content);
        response.put("timestamp", System.currentTimeMillis());
        response.put("type", "message");
        
        // 发送给接收者（点对点）
        messagingTemplate.convertAndSendToUser(
            receiverId.toString(),
            "/queue/messages",
            response
        );
        
        // 也发送给发送者确认
        messagingTemplate.convertAndSendToUser(
            senderId.toString(),
            "/queue/messages",
            response
        );
    }
}


