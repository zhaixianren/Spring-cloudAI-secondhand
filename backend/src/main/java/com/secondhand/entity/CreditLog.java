package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Credit score change log, mapped to `credit_log`.
 */
public class CreditLog {
	private Integer logId;
	private Integer userId;
	private Byte scoreChange;
	private String reason;
	private Integer operatorId;
	private LocalDateTime createTime;

	public Integer getLogId() { return logId; }
	public void setLogId(Integer logId) { this.logId = logId; }
	public Integer getUserId() { return userId; }
	public void setUserId(Integer userId) { this.userId = userId; }
	public Byte getScoreChange() { return scoreChange; }
	public void setScoreChange(Byte scoreChange) { this.scoreChange = scoreChange; }
	public String getReason() { return reason; }
	public void setReason(String reason) { this.reason = reason; }
	public Integer getOperatorId() { return operatorId; }
	public void setOperatorId(Integer operatorId) { this.operatorId = operatorId; }
	public LocalDateTime getCreateTime() { return createTime; }
	public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
