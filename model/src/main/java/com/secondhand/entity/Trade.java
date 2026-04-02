package com.secondhand.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Trade entity mapped to `trade` records.
 */
@Data
@NoArgsConstructor
public class Trade {
    private Integer tradeId;
    private Integer goodsId;
    private Integer sellerId;
    private Integer buyerId;
    private BigDecimal tradePrice;
    private Byte tradeStatus;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
