package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Follow entity mapped to `follow` table.
 */
@TableName("follow")
@Data
@NoArgsConstructor
public class Follow {
    @TableId(value = "follow_id", type = IdType.AUTO)
    private Integer followId;
    private Integer followerId; // 关注者ID
    private Integer followingId; // 被关注者ID（卖家）
    private LocalDateTime createTime;
}
