package com.secondhand.service;

import java.util.List;
import java.util.Map;

public interface NotificationService {
    /**
     * 创建通知
     */
    void createNotification(Integer userId, String type, String title, String content, 
                           Integer relatedId, String relatedType, String actionUrl);
    
    /**
     * 获取用户的通知列表
     */
    List<Map<String, Object>> getUserNotifications(Integer userId, int page, int size);
    
    /**
     * 获取未读通知数量
     */
    Long getUnreadCount(Integer userId);
    
    /**
     * 标记通知为已读
     */
    boolean markAsRead(Integer notificationId, Integer userId);
    
    /**
     * 标记所有通知为已读
     */
    boolean markAllAsRead(Integer userId);
    
    /**
     * 删除通知
     */
    boolean deleteNotification(Integer notificationId, Integer userId);
}

