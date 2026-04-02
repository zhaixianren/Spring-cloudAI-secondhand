package com.secondhand.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 官方客服账号（user 表主键），需与前端 VITE_CUSTOMER_SERVICE_USER_ID 一致。
 */
@ConfigurationProperties(prefix = "customer-service")
public class CustomerServiceProperties {

    private boolean enabled = true;
    /** 客服用户 ID（如 5） */
    private int userId = 5;
    private String displayName = "闲人客服";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }
}
