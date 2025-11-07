package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * GoodsRating entity mapped to table `goods_rating`.
 */
public class GoodsRating {
    private Integer ratingId;
    private Integer orderId;
    private Integer goodsId;
    private Integer buyerId;
    private Integer sellerId;
    private Byte rating;
    private String comment;
    private Byte isAuto;
    private LocalDateTime createTime;

    public Integer getRatingId() { return ratingId; }
    public void setRatingId(Integer ratingId) { this.ratingId = ratingId; }
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public Integer getGoodsId() { return goodsId; }
    public void setGoodsId(Integer goodsId) { this.goodsId = goodsId; }
    public Integer getBuyerId() { return buyerId; }
    public void setBuyerId(Integer buyerId) { this.buyerId = buyerId; }
    public Integer getSellerId() { return sellerId; }
    public void setSellerId(Integer sellerId) { this.sellerId = sellerId; }
    public Byte getRating() { return rating; }
    public void setRating(Byte rating) { this.rating = rating; }
    public void setRating(Integer rating) {
        if (rating != null) {
            this.rating = rating.byteValue();
        } else {
            this.rating = null;
        }
    }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public Byte getIsAuto() { return isAuto; }
    public void setIsAuto(Byte isAuto) { this.isAuto = isAuto; }
    public void setIsAuto(Integer isAuto) {
        if (isAuto != null) {
            this.isAuto = isAuto.byteValue();
        } else {
            this.isAuto = null;
        }
    }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}

