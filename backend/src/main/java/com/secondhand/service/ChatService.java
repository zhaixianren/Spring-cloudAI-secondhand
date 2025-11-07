package com.secondhand.service;

import java.util.Map;
import java.util.List;

public interface ChatService {
    /**
     * 获取或创建聊天会话
     */
    Integer getOrCreateSession(Integer user1Id, Integer user2Id, Integer goodsId);
    
    /**
     * 发送消息
     */
    Integer sendMessage(Integer senderId, Integer receiverId, String content, Integer sessionId);
    
    /**
     * 获取用户的聊天会话列表
     */
    List<Map<String, Object>> getSessionList(Integer userId);
    
    /**
     * 获取会话的消息列表
     */
    Map<String, Object> getMessages(Integer sessionId, Integer userId, int page, int size);
    
    /**
     * 标记消息为已读
     */
    boolean markAsRead(Integer sessionId, Integer userId);
    
    /**
     * 获取未读消息数
     */
    Long getUnreadCount(Integer userId);
}


