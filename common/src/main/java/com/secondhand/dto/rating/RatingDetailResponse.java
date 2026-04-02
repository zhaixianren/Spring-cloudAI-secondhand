package com.secondhand.dto.rating;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RatingDetailResponse {
    private Integer ratingId;
    private Integer orderId;
    private Integer goodsId;
    private Integer buyerId;
    private Integer sellerId;
    private Byte rating;
    private String comment;
    private Boolean isAuto;
    private LocalDateTime createTime;
}
