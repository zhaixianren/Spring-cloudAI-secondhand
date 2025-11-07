package com.secondhand.service.impl;

import com.secondhand.entity.ChatMessage;
import com.secondhand.entity.ChatSession;
import com.secondhand.entity.User;
import com.secondhand.mapper.ChatMessageMapper;
import com.secondhand.mapper.ChatSessionMapper;
import com.secondhand.mapper.UserMapper;
import com.secondhand.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ChatServiceImpl implements ChatService {
    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final UserMapper userMapper;
    private static final Logger log = LoggerFactory.getLogger(ChatServiceImpl.class);

    public ChatServiceImpl(ChatSessionMapper sessionMapper, ChatMessageMapper messageMapper, UserMapper userMapper) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public Integer getOrCreateSession(Integer user1Id, Integer user2Id, Integer goodsId) {
        // 确保user1Id < user2Id，保持一致性
        if (user1Id > user2Id) {
            Integer temp = user1Id;
            user1Id = user2Id;
            user2Id = temp;
        }
        
        ChatSession session = sessionMapper.selectByUserPair(user1Id, user2Id);
        if (session == null) {
            session = new ChatSession();
            session.setUser1Id(user1Id);
            session.setUser2Id(user2Id);
            session.setGoodsId(goodsId);
            session.setUser1Unread(0);
            session.setUser2Unread(0);
            sessionMapper.insert(session);
            log.info("Created chat session: {} between users {} and {}", session.getSessionId(), user1Id, user2Id);
        }
        return session.getSessionId();
    }

    @Override
    @Transactional
    public Integer sendMessage(Integer senderId, Integer receiverId, String content, Integer sessionId) {
        if (sessionId == null) {
            // 如果没有提供sessionId，获取或创建会话
            Integer user1Id = Math.min(senderId, receiverId);
            Integer user2Id = Math.max(senderId, receiverId);
            sessionId = getOrCreateSession(user1Id, user2Id, null);
        }
        
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setMessageType((byte)0); // 0: 文本消息
        message.setIsRead((byte)0);
        
        messageMapper.insert(message);
        
        // 更新会话的最后消息
        sessionMapper.updateLastMessage(sessionId, content, senderId);
        
        log.info("Message sent: sessionId={}, senderId={}, receiverId={}", sessionId, senderId, receiverId);
        return message.getMessageId();
    }

    @Override
    public List<Map<String, Object>> getSessionList(Integer userId) {
        List<ChatSession> sessions = sessionMapper.selectByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (ChatSession session : sessions) {
            Map<String, Object> item = new HashMap<>();
            item.put("sessionId", session.getSessionId());
            item.put("goodsId", session.getGoodsId());
            item.put("lastMessage", session.getLastMessage());
            item.put("lastMessageTime", session.getLastMessageTime());
            
            // 获取对方用户信息
            Integer otherUserId = session.getUser1Id().equals(userId) ? session.getUser2Id() : session.getUser1Id();
            User otherUser = userMapper.selectById(otherUserId);
            if (otherUser != null) {
                Map<String, Object> userInfo = new HashMap<>();
                userInfo.put("userId", otherUser.getUserId());
                userInfo.put("nickname", otherUser.getNickname());
                userInfo.put("avatarUrl", otherUser.getAvatarUrl());
                item.put("otherUser", userInfo);
            }
            
            // 获取未读数
            int unreadCount = session.getUser1Id().equals(userId) ? 
                (session.getUser1Unread() != null ? session.getUser1Unread() : 0) :
                (session.getUser2Unread() != null ? session.getUser2Unread() : 0);
            item.put("unreadCount", unreadCount);
            
            result.add(item);
        }
        
        return result;
    }

    @Override
    public Map<String, Object> getMessages(Integer sessionId, Integer userId, int page, int size) {
        int offset = (page - 1) * size;
        List<ChatMessage> messages = messageMapper.selectBySessionId(sessionId, offset, size);
        Long total = messageMapper.countBySessionId(sessionId);
        long pages = (total + size - 1) / size;
        
        // 反转列表，让最新的消息在最后
        Collections.reverse(messages);
        
        // 标记消息为已读
        markAsRead(sessionId, userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("records", messages);
        result.put("total", total);
        result.put("size", size);
        result.put("current", page);
        result.put("pages", pages);
        return result;
    }

    @Override
    @Transactional
    public boolean markAsRead(Integer sessionId, Integer userId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) return false;
        
        // 清除未读数
        if (session.getUser1Id().equals(userId)) {
            sessionMapper.clearUser1Unread(sessionId, userId);
        } else if (session.getUser2Id().equals(userId)) {
            sessionMapper.clearUser2Unread(sessionId, userId);
        }
        
        // 标记消息为已读
        messageMapper.markAsRead(sessionId, userId);
        return true;
    }

    @Override
    public Long getUnreadCount(Integer userId) {
        // 计算所有会话的未读消息总数
        List<ChatSession> sessions = sessionMapper.selectByUserId(userId);
        long totalUnread = 0;
        for (ChatSession session : sessions) {
            if (session.getUser1Id().equals(userId)) {
                totalUnread += (session.getUser1Unread() != null ? session.getUser1Unread() : 0);
            } else if (session.getUser2Id().equals(userId)) {
                totalUnread += (session.getUser2Unread() != null ? session.getUser2Unread() : 0);
            }
        }
        return totalUnread;
    }
}


