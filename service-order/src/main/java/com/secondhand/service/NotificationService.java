package com.secondhand.service;

/**
 * 通知服务接口占位：order 在 confirm* 阶段发通知。
 * 后续拆分后改为 Feign 调用。
 */
public interface NotificationService {
    void createNotification(Integer userId, String type, String title, String content,
                             Integer relatedId, String relatedType, String actionUrl);
}

