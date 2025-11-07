package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Chat message entity mapped to table `chat_message`.
 */
public class ChatMessage {
    private Integer messageId;
    private Integer sessionId;
    private Integer senderId;
    private Integer receiverId;
    private String content;
    private Byte messageType;
    private Byte isRead;
    private LocalDateTime createTime;

    public Integer getMessageId() { return messageId; }
    public void setMessageId(Integer messageId) { this.messageId = messageId; }
    
    public Integer getSessionId() { return sessionId; }
    public void setSessionId(Integer sessionId) { this.sessionId = sessionId; }
    
    public Integer getSenderId() { return senderId; }
    public void setSenderId(Integer senderId) { this.senderId = senderId; }
    
    public Integer getReceiverId() { return receiverId; }
    public void setReceiverId(Integer receiverId) { this.receiverId = receiverId; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public Byte getMessageType() { return messageType; }
    public void setMessageType(Byte messageType) { this.messageType = messageType; }
    
    public Byte getIsRead() { return isRead; }
    public void setIsRead(Byte isRead) { this.isRead = isRead; }
    
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}


