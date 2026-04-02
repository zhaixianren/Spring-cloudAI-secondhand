package com.secondhand.controller;

import com.secondhand.entity.ChatMessage;
import com.secondhand.service.ChatService;
import com.secondhand.service.CustomerAiReplyService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

@Controller
public class ChatWebSocketController {
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;
    private final CustomerAiReplyService customerAiReplyService;

    public ChatWebSocketController(ChatService chatService, SimpMessagingTemplate messagingTemplate,
                                   CustomerAiReplyService customerAiReplyService) {
        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
        this.customerAiReplyService = customerAiReplyService;
    }

    @MessageMapping("/chat/send")
    public void sendMessage(@Payload Map<String, Object> payload, Principal principal) {
        Integer senderId = (Integer) payload.get("senderId");
        Integer receiverId = (Integer) payload.get("receiverId");
        Integer sessionId = (Integer) payload.get("sessionId");
        String content = (String) payload.get("content");

        if (principal == null || principal.getName() == null) return;

        Integer principalUserId;
        try {
            principalUserId = Integer.valueOf(principal.getName());
        } catch (Exception e) {
            return;
        }

        if (senderId == null || !principalUserId.equals(senderId)) return;
        if (senderId == null || receiverId == null || content == null || content.trim().isEmpty()) return;

        ChatMessage sent = chatService.sendMessage(senderId, receiverId, content, sessionId);
        Integer messageId = sent.getMessageId();
        Integer actualSessionId = sent.getSessionId();

        Map<String, Object> response = new HashMap<>();
        response.put("messageId", messageId);
        response.put("sessionId", actualSessionId);
        response.put("senderId", senderId);
        response.put("receiverId", receiverId);
        response.put("content", content);
        response.put("timestamp", System.currentTimeMillis());
        response.put("type", "message");

        messagingTemplate.convertAndSendToUser(
                receiverId.toString(),
                "/queue/messages",
                response
        );
        messagingTemplate.convertAndSendToUser(
                senderId.toString(),
                "/queue/messages",
                response
        );

        customerAiReplyService.scheduleReplyAfterUserMessage(actualSessionId, senderId, receiverId);
    }
}

