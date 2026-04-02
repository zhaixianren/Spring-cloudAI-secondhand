package com.secondhand.service;

import com.secondhand.entity.ChatMessage;

import java.util.List;
import java.util.Map;

public interface ChatService {
    Integer getOrCreateSession(Integer user1Id, Integer user2Id, Integer goodsId);

    ChatMessage sendMessage(Integer senderId, Integer receiverId, String content, Integer sessionId);

    List<Map<String, Object>> getSessionList(Integer userId);

    Map<String, Object> getMessages(Integer sessionId, Integer userId, int page, int size);

    boolean markAsRead(Integer sessionId, Integer userId);

    Long getUnreadCount(Integer userId);
}

