package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Chat session entity mapped to table `chat_session`.
 */
public class ChatSession {
    private Integer sessionId;
    private Integer user1Id;
    private Integer user2Id;
    private Integer goodsId;
    private String lastMessage;
    private LocalDateTime lastMessageTime;
    private Integer user1Unread;
    private Integer user2Unread;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Integer getSessionId() { return sessionId; }
    public void setSessionId(Integer sessionId) { this.sessionId = sessionId; }
    
    public Integer getUser1Id() { return user1Id; }
    public void setUser1Id(Integer user1Id) { this.user1Id = user1Id; }
    
    public Integer getUser2Id() { return user2Id; }
    public void setUser2Id(Integer user2Id) { this.user2Id = user2Id; }
    
    public Integer getGoodsId() { return goodsId; }
    public void setGoodsId(Integer goodsId) { this.goodsId = goodsId; }
    
    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
    
    public LocalDateTime getLastMessageTime() { return lastMessageTime; }
    public void setLastMessageTime(LocalDateTime lastMessageTime) { this.lastMessageTime = lastMessageTime; }
    
    public Integer getUser1Unread() { return user1Unread; }
    public void setUser1Unread(Integer user1Unread) { this.user1Unread = user1Unread; }
    
    public Integer getUser2Unread() { return user2Unread; }
    public void setUser2Unread(Integer user2Unread) { this.user2Unread = user2Unread; }
    
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}


