package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Collect(entity) mapped to `collect` (favorites).
 */
public class Collect {
	private Integer collectId;
	private Integer userId;
	private Integer goodsId;
	private LocalDateTime createTime;

	public Integer getCollectId() { return collectId; }
	public void setCollectId(Integer collectId) { this.collectId = collectId; }
	public Integer getUserId() { return userId; }
	public void setUserId(Integer userId) { this.userId = userId; }
	public Integer getGoodsId() { return goodsId; }
	public void setGoodsId(Integer goodsId) { this.goodsId = goodsId; }
	public LocalDateTime getCreateTime() { return createTime; }
	public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
