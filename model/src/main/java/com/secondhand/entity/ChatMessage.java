package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Chat message entity mapped to table `chat_message`.
 */
@TableName("chat_message")
@Data
@NoArgsConstructor
public class ChatMessage {
    @TableId(value = "message_id", type = IdType.AUTO)
    private Integer messageId;
    private Integer sessionId;
    private Integer senderId;
    private Integer receiverId;
    private String content;
    private Byte messageType;
    private Byte isRead;
    private LocalDateTime createTime;
}
