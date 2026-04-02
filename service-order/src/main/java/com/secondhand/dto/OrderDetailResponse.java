package com.secondhand.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderDetailResponse {
    private Integer orderId;
    private String orderNo;
    private Integer buyerId;
    private Integer sellerId;
    private Integer goodsId;
    private String goodsTitle;
    private BigDecimal goodsPrice;
    private String goodsImage;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Byte orderStatus;
    private LocalDateTime payTime;
    private LocalDateTime shipTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private UserInfo buyer;
    private UserInfo seller;

    @Data
    public static class UserInfo {
        private Integer userId;
        private String nickname;
        private String avatarUrl;
    }
}
