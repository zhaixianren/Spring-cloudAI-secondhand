package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Collect(entity) mapped to `collect` (favorites).
 */
@TableName("collect")
@Data
@NoArgsConstructor
public class Collect {
    @TableId(value = "collect_id", type = IdType.AUTO)
    private Integer collectId;
    private Integer userId;
    private Integer goodsId;
    private LocalDateTime createTime;
}
