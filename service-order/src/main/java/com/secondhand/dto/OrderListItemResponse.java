package com.secondhand.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderListItemResponse {
    private Integer orderId;
    private String orderNo;
    private Integer buyerId;
    private Integer sellerId;
    private Integer goodsId;
    private String goodsTitle;
    private BigDecimal goodsPrice;
    private String goodsImage;
    private Byte orderStatus;
    private Byte status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
