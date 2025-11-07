package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Goods image entity mapped to `goods_image`.
 */
public class GoodsImage {
    private Integer imageId;
    private Integer goodsId;
    private String imageUrl;
    private Byte sortOrder;
    private LocalDateTime createTime;

    public Integer getImageId() { return imageId; }
    public void setImageId(Integer imageId) { this.imageId = imageId; }
    public Integer getGoodsId() { return goodsId; }
    public void setGoodsId(Integer goodsId) { this.goodsId = goodsId; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public Byte getSortOrder() { return sortOrder; }
    public void setSortOrder(Byte sortOrder) { this.sortOrder = sortOrder; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}


