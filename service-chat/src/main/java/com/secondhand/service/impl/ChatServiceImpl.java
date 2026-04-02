package com.secondhand.service.impl;

import com.secondhand.client.UserFeignClient;
import com.secondhand.common.ApiResponse;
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

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private UserFeignClient userFeignClient;

    public ChatServiceImpl(ChatSessionMapper sessionMapper, ChatMessageMapper messageMapper, UserMapper userMapper) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public Integer getOrCreateSession(Integer user1Id, Integer user2Id, Integer goodsId) {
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
    public ChatMessage sendMessage(Integer senderId, Integer receiverId, String content, Integer sessionId) {
        if (sessionId == null) {
            Integer user1Id = Math.min(senderId, receiverId);
            Integer user2Id = Math.max(senderId, receiverId);
            sessionId = getOrCreateSession(user1Id, user2Id, null);
        }

        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setSenderId(senderId);
        message.setReceiverId(receiverId);
        message.setContent(content);
        message.setMessageType((byte) 0);
        message.setIsRead((byte) 0);

        messageMapper.insert(message);

        sessionMapper.updateLastMessage(sessionId, content, senderId);

        log.info("Message sent: sessionId={}, senderId={}, receiverId={}", sessionId, senderId, receiverId);
        return message;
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

            Integer otherUserId = session.getUser1Id().equals(userId) ? session.getUser2Id() : session.getUser1Id();
            item.put("otherUserId", otherUserId);
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("userId", otherUserId);

            // 优先从 service-user 获取真实昵称/头像，避免依赖 chat 库本地 user 表。
            boolean loadedByFeign = false;
            if (userFeignClient != null) {
                try {
                    ApiResponse<Map<String, Object>> resp = userFeignClient.publicProfile(otherUserId);
                    Map<String, Object> data = resp != null ? resp.getData() : null;
                    if (data != null) {
                        Object nickname = data.get("nickname");
                        Object avatarUrl = data.get("avatarUrl");
                        if (nickname != null) {
                            userInfo.put("nickname", String.valueOf(nickname));
                        }
                        userInfo.put("avatarUrl", avatarUrl != null ? String.valueOf(avatarUrl) : null);
                        loadedByFeign = true;
                    }
                } catch (Exception ignored) {
                    // Feign 失败则降级本地查询。
                }
            }

            if (!loadedByFeign) {
                User otherUser = userMapper.selectById(otherUserId);
                if (otherUser != null) {
                    userInfo.put("nickname", otherUser.getNickname());
                    userInfo.put("avatarUrl", otherUser.getAvatarUrl());
                } else {
                    // 微服务拆分后，本库可能没有 user 数据，兜底展示，避免前端出现 undefined
                    userInfo.put("nickname", "用户" + otherUserId);
                    userInfo.put("avatarUrl", null);
                }
            }

            if (userInfo.get("nickname") == null) {
                userInfo.put("nickname", "用户" + otherUserId);
                userInfo.put("avatarUrl", null);
            }
            item.put("otherUser", userInfo);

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

        Collections.reverse(messages);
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

        if (session.getUser1Id().equals(userId)) {
            sessionMapper.clearUser1Unread(sessionId, userId);
        } else if (session.getUser2Id().equals(userId)) {
            sessionMapper.clearUser2Unread(sessionId, userId);
        }

        messageMapper.markAsRead(sessionId, userId);
        return true;
    }

    @Override
    public Long getUnreadCount(Integer userId) {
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

