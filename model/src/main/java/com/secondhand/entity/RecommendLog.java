package com.secondhand.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Recommendation execution log, mapped to `recommend_log`.
 */
@Data
@NoArgsConstructor
public class RecommendLog {
    private Integer logId;
    private Integer userId;
    private Integer goodsId;
    private String imageUrl;
    private String recommendGoodsIds;
    private Byte recommendType;
    private LocalDateTime createTime;
}
