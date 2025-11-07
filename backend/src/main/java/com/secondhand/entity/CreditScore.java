package com.secondhand.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Credit score snapshot per user, mapped to `credit_score`.
 */
public class CreditScore {
	private Integer creditId;
	private Integer userId;
	private Byte creditScore;
	private BigDecimal completionRate;
	private BigDecimal disputeRate;
	private LocalDateTime lastUpdateTime;

	public Integer getCreditId() { return creditId; }
	public void setCreditId(Integer creditId) { this.creditId = creditId; }
	public Integer getUserId() { return userId; }
	public void setUserId(Integer userId) { this.userId = userId; }
	public Byte getCreditScore() { return creditScore; }
	public void setCreditScore(Byte creditScore) { this.creditScore = creditScore; }
	public java.math.BigDecimal getCompletionRate() { return completionRate; }
	public void setCompletionRate(java.math.BigDecimal completionRate) { this.completionRate = completionRate; }
	public java.math.BigDecimal getDisputeRate() { return disputeRate; }
	public void setDisputeRate(java.math.BigDecimal disputeRate) { this.disputeRate = disputeRate; }
	public LocalDateTime getLastUpdateTime() { return lastUpdateTime; }
	public void setLastUpdateTime(LocalDateTime lastUpdateTime) { this.lastUpdateTime = lastUpdateTime; }
}
