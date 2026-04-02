package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Notification entity mapped to table `notification`.
 */
@TableName("notification")
@Data
@NoArgsConstructor
public class Notification {
    @TableId(value = "notification_id", type = IdType.AUTO)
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

    public void setIsRead(Integer isRead) {
        if (isRead != null) {
            this.isRead = isRead.byteValue();
        } else {
            this.isRead = null;
        }
    }
}
