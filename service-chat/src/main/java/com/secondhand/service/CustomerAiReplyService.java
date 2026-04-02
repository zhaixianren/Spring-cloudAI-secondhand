package com.secondhand.service;

import com.secondhand.config.AiDeepseekProperties;
import com.secondhand.config.CustomerServiceProperties;
import com.secondhand.entity.ChatMessage;
import com.secondhand.mapper.ChatMessageMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 用户向官方客服账号发消息后，异步调用 DeepSeek 并以客服身份回复。
 */
@Service
public class CustomerAiReplyService {

    private static final Logger log = LoggerFactory.getLogger(CustomerAiReplyService.class);

    private static final String FALLBACK_REPLY = "抱歉，智能客服暂时无法响应，请稍后再试或联系人工协助。";

    private final CustomerServiceProperties customerProps;
    private final AiDeepseekProperties aiProps;
    private final ChatMessageMapper chatMessageMapper;
    private final ChatService chatService;
    private final DeepSeekChatClient deepSeekChatClient;
    private final SimpMessagingTemplate messagingTemplate;

    public CustomerAiReplyService(
            CustomerServiceProperties customerProps,
            AiDeepseekProperties aiProps,
            ChatMessageMapper chatMessageMapper,
            ChatService chatService,
            DeepSeekChatClient deepSeekChatClient,
            SimpMessagingTemplate messagingTemplate) {
        this.customerProps = customerProps;
        this.aiProps = aiProps;
        this.chatMessageMapper = chatMessageMapper;
        this.chatService = chatService;
        this.deepSeekChatClient = deepSeekChatClient;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * 在「用户 -> 客服」消息已成功落库后调用；异步执行，不阻塞 HTTP/WebSocket。
     */
    @Async
    public void scheduleReplyAfterUserMessage(Integer sessionId, Integer userId, Integer receiverCustomerId) {
        if (!customerProps.isEnabled() || !aiProps.isEnabled()) {
            return;
        }
        if (sessionId == null || userId == null || receiverCustomerId == null) {
            return;
        }
        if (receiverCustomerId != customerProps.getUserId()) {
            return;
        }
        if (userId == customerProps.getUserId()) {
            return;
        }

        int limit = Math.max(4, aiProps.getContextMessagePairs() * 2);
        List<ChatMessage> recent = chatMessageMapper.selectRecentBySessionId(sessionId, limit);
        Collections.reverse(recent);

        int customerId = customerProps.getUserId();
        List<Map<String, String>> apiMessages = new ArrayList<>();
        apiMessages.add(Map.of("role", "system", "content", aiProps.getSystemPrompt()));
        for (ChatMessage m : recent) {
            String text = m.getContent() == null ? "" : m.getContent().trim();
            if (text.isEmpty()) {
                continue;
            }
            if (m.getSenderId() != null && m.getSenderId().equals(customerId)) {
                apiMessages.add(Map.of("role", "assistant", "content", text));
            } else {
                apiMessages.add(Map.of("role", "user", "content", text));
            }
        }

        if (aiProps.isStreamEnabled()) {
            String streamId = UUID.randomUUID().toString();
            pushAiStreamStart(streamId, sessionId, userId, customerId);
            long t0 = System.currentTimeMillis();
            String reply = deepSeekChatClient.streamComplete(
                    apiMessages,
                    accumulated -> pushAiStreamDelta(streamId, sessionId, userId, customerId, accumulated));
            log.info("DeepSeek 流式调用结束耗时 {} ms（含增量推送）", System.currentTimeMillis() - t0);
            if (reply == null || reply.isBlank()) {
                reply = deepSeekChatClient.complete(apiMessages);
            }
            if (reply == null || reply.isBlank()) {
                reply = FALLBACK_REPLY;
            }
            try {
                ChatMessage bot = chatService.sendMessage(customerId, userId, reply, sessionId);
                pushAiStreamEnd(streamId, bot, userId, customerId);
            } catch (Exception e) {
                log.warn("保存 AI 客服回复失败: {}", e.getMessage());
            }
            return;
        }

        long t0 = System.currentTimeMillis();
        String reply = deepSeekChatClient.complete(apiMessages);
        log.info("DeepSeek 客服回复耗时 {} ms（非流式）", System.currentTimeMillis() - t0);
        if (reply == null || reply.isBlank()) {
            reply = FALLBACK_REPLY;
        }

        try {
            ChatMessage bot = chatService.sendMessage(customerId, userId, reply, sessionId);
            pushWs(bot, userId, customerId);
        } catch (Exception e) {
            log.warn("保存 AI 客服回复失败: {}", e.getMessage());
        }
    }

    private void pushAiStreamStart(String streamId, Integer sessionId, Integer userId, Integer customerId) {
        Map<String, Object> ws = new HashMap<>();
        ws.put("type", "ai_stream_start");
        ws.put("streamId", streamId);
        ws.put("sessionId", sessionId);
        ws.put("senderId", customerId);
        ws.put("receiverId", userId);
        ws.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSendToUser(userId.toString(), "/queue/messages", ws);
        messagingTemplate.convertAndSendToUser(customerId.toString(), "/queue/messages", ws);
    }

    private void pushAiStreamDelta(String streamId, Integer sessionId, Integer userId, Integer customerId, String accumulated) {
        Map<String, Object> ws = new HashMap<>();
        ws.put("type", "ai_stream_delta");
        ws.put("streamId", streamId);
        ws.put("sessionId", sessionId);
        ws.put("senderId", customerId);
        ws.put("receiverId", userId);
        ws.put("content", accumulated);
        ws.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSendToUser(userId.toString(), "/queue/messages", ws);
        messagingTemplate.convertAndSendToUser(customerId.toString(), "/queue/messages", ws);
    }

    private void pushAiStreamEnd(String streamId, ChatMessage bot, Integer userId, Integer customerId) {
        Map<String, Object> ws = new HashMap<>();
        ws.put("type", "ai_stream_end");
        ws.put("streamId", streamId);
        ws.put("messageId", bot.getMessageId());
        ws.put("sessionId", bot.getSessionId());
        ws.put("senderId", customerId);
        ws.put("receiverId", userId);
        ws.put("content", bot.getContent());
        ws.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSendToUser(userId.toString(), "/queue/messages", ws);
        messagingTemplate.convertAndSendToUser(customerId.toString(), "/queue/messages", ws);
    }

    private void pushWs(ChatMessage bot, Integer userId, Integer customerId) {
        Map<String, Object> ws = new HashMap<>();
        ws.put("messageId", bot.getMessageId());
        ws.put("sessionId", bot.getSessionId());
        ws.put("senderId", customerId);
        ws.put("receiverId", userId);
        ws.put("content", bot.getContent());
        ws.put("timestamp", System.currentTimeMillis());
        ws.put("type", "message");
        messagingTemplate.convertAndSendToUser(userId.toString(), "/queue/messages", ws);
        messagingTemplate.convertAndSendToUser(customerId.toString(), "/queue/messages", ws);
    }
}
