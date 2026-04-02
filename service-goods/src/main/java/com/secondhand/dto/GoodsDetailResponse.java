package com.secondhand.dto;

import com.secondhand.entity.GoodsImage;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class GoodsDetailResponse {
    private GoodsInfo goods;
    private List<GoodsImage> images;
    private SellerInfo seller;
    private Boolean isCollected;

    @Data
    public static class GoodsInfo {
        private Integer goodsId;
        private Integer userId;
        private Integer categoryId;
        private String title;
        private String description;
        private BigDecimal price;
        private BigDecimal originalPrice;
        private Byte status;
        private String auditReason;
        private Integer viewCount;
        private Integer collectCount;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }

    @Data
    public static class SellerInfo {
        private Integer userId;
        private String nickname;
        private String avatarUrl;
        private Byte creditScore;
        private String creditLevel;
        private Long followerCount;
    }
}
