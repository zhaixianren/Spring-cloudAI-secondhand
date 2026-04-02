package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Chat session entity mapped to table `chat_session`.
 */
@TableName("chat_session")
@Data
@NoArgsConstructor
public class ChatSession {
    @TableId(value = "session_id", type = IdType.AUTO)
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
}
