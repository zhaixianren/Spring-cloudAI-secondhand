package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Credit score change log, mapped to `credit_log`.
 */
@TableName("credit_log")
@Data
@NoArgsConstructor
public class CreditLog {
    @TableId(value = "log_id", type = IdType.AUTO)
    private Integer logId;
    private Integer userId;
    private Byte scoreChange;
    private String reason;
    private Integer operatorId;
    private LocalDateTime createTime;
}
