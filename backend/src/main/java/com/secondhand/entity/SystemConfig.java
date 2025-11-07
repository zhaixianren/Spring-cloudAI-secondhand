package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * System configuration key-value entries, mapped to `system_config`.
 */
public class SystemConfig {
	private Integer configId;
	private String configKey;
	private String configValue;
	private String configDesc;
	private LocalDateTime updateTime;

	public Integer getConfigId() { return configId; }
	public void setConfigId(Integer configId) { this.configId = configId; }
	public String getConfigKey() { return configKey; }
	public void setConfigKey(String configKey) { this.configKey = configKey; }
	public String getConfigValue() { return configValue; }
	public void setConfigValue(String configValue) { this.configValue = configValue; }
	public String getConfigDesc() { return configDesc; }
	public void setConfigDesc(String configDesc) { this.configDesc = configDesc; }
	public LocalDateTime getUpdateTime() { return updateTime; }
	public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
