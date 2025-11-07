package com.secondhand.service.impl;

import com.secondhand.entity.Notification;
import com.secondhand.mapper.NotificationMapper;
import com.secondhand.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationServiceImpl implements NotificationService {
    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Override
    @Transactional
    public void createNotification(Integer userId, String type, String title, String content,
                                  Integer relatedId, String relatedType, String actionUrl) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRelatedId(relatedId);
        notification.setRelatedType(relatedType);
        notification.setActionUrl(actionUrl);
        notification.setIsRead((byte) 0);
        
        notificationMapper.insert(notification);
    }

    @Override
    public List<Map<String, Object>> getUserNotifications(Integer userId, int page, int size) {
        int offset = (page - 1) * size;
        List<Notification> notifications = notificationMapper.selectByUserIdWithPage(userId, offset, size);
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (Notification notification : notifications) {
            Map<String, Object> map = new HashMap<>();
            map.put("notificationId", notification.getNotificationId());
            map.put("userId", notification.getUserId());
            map.put("type", notification.getType());
            map.put("title", notification.getTitle());
            map.put("content", notification.getContent());
            map.put("relatedId", notification.getRelatedId());
            map.put("relatedType", notification.getRelatedType());
            map.put("isRead", notification.getIsRead() != null && notification.getIsRead() == 1);
            map.put("actionUrl", notification.getActionUrl());
            map.put("createTime", notification.getCreateTime());
            result.add(map);
        }
        return result;
    }

    @Override
    public Long getUnreadCount(Integer userId) {
        return notificationMapper.countUnreadByUserId(userId);
    }

    @Override
    @Transactional
    public boolean markAsRead(Integer notificationId, Integer userId) {
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification == null || !notification.getUserId().equals(userId)) {
            return false;
        }
        int result = notificationMapper.markAsRead(notificationId);
        return result > 0;
    }

    @Override
    @Transactional
    public boolean markAllAsRead(Integer userId) {
        int result = notificationMapper.markAllAsRead(userId);
        return result > 0;
    }

    @Override
    @Transactional
    public boolean deleteNotification(Integer notificationId, Integer userId) {
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification == null || !notification.getUserId().equals(userId)) {
            return false;
        }
        int result = notificationMapper.deleteById(notificationId);
        return result > 0;
    }
}

