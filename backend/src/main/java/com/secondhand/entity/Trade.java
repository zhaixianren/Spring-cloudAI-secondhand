package com.secondhand.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Trade entity mapped to `trade` records.
 */
public class Trade {
	private Integer tradeId;
	private Integer goodsId;
	private Integer sellerId;
	private Integer buyerId;
	private BigDecimal tradePrice;
	private Byte tradeStatus;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;

	public Integer getTradeId() { return tradeId; }
	public void setTradeId(Integer tradeId) { this.tradeId = tradeId; }
	public Integer getGoodsId() { return goodsId; }
	public void setGoodsId(Integer goodsId) { this.goodsId = goodsId; }
	public Integer getSellerId() { return sellerId; }
	public void setSellerId(Integer sellerId) { this.sellerId = sellerId; }
	public Integer getBuyerId() { return buyerId; }
	public void setBuyerId(Integer buyerId) { this.buyerId = buyerId; }
	public BigDecimal getTradePrice() { return tradePrice; }
	public void setTradePrice(BigDecimal tradePrice) { this.tradePrice = tradePrice; }
	public Byte getTradeStatus() { return tradeStatus; }
	public void setTradeStatus(Byte tradeStatus) { this.tradeStatus = tradeStatus; }
	public LocalDateTime getCreateTime() { return createTime; }
	public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
	public LocalDateTime getUpdateTime() { return updateTime; }
	public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
