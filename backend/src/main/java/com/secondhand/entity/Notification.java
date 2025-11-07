package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Notification entity mapped to table `notification`.
 */
public class Notification {
    private Integer notificationId;
    private Integer userId;
    private String type;
    private String title;
    private String content;
    private Integer relatedId;
    private String relatedType;
    private Byte isRead;
    private String actionUrl;
    private LocalDateTime createTime;

    public Integer getNotificationId() { return notificationId; }
    public void setNotificationId(Integer notificationId) { this.notificationId = notificationId; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Integer getRelatedId() { return relatedId; }
    public void setRelatedId(Integer relatedId) { this.relatedId = relatedId; }
    public String getRelatedType() { return relatedType; }
    public void setRelatedType(String relatedType) { this.relatedType = relatedType; }
    public Byte getIsRead() { return isRead; }
    public void setIsRead(Byte isRead) { this.isRead = isRead; }
    public void setIsRead(Integer isRead) {
        if (isRead != null) {
            this.isRead = isRead.byteValue();
        } else {
            this.isRead = null;
        }
    }
    public String getActionUrl() { return actionUrl; }
    public void setActionUrl(String actionUrl) { this.actionUrl = actionUrl; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}

