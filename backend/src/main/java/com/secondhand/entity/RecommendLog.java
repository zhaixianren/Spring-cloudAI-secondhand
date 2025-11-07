package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Recommendation execution log, mapped to `recommend_log`.
 */
public class RecommendLog {
	private Integer logId;
	private Integer userId;
	private Integer goodsId;
	private String imageUrl;
	private String recommendGoodsIds;
	private Byte recommendType;
	private LocalDateTime createTime;

	public Integer getLogId() { return logId; }
	public void setLogId(Integer logId) { this.logId = logId; }
	public Integer getUserId() { return userId; }
	public void setUserId(Integer userId) { this.userId = userId; }
	public Integer getGoodsId() { return goodsId; }
	public void setGoodsId(Integer goodsId) { this.goodsId = goodsId; }
	public String getImageUrl() { return imageUrl; }
	public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
	public String getRecommendGoodsIds() { return recommendGoodsIds; }
	public void setRecommendGoodsIds(String recommendGoodsIds) { this.recommendGoodsIds = recommendGoodsIds; }
	public Byte getRecommendType() { return recommendType; }
	public void setRecommendType(Byte recommendType) { this.recommendType = recommendType; }
	public LocalDateTime getCreateTime() { return createTime; }
	public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
