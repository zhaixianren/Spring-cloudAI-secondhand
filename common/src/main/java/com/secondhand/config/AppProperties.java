package com.secondhand.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 应用级自定义配置属性，对应 application.yml 中的 app.*
 */
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String uploadDir = "uploads";
    private int recommendCount = 5;

    public String getUploadDir() { return uploadDir; }

    public void setUploadDir(String uploadDir) { this.uploadDir = uploadDir; }

    public int getRecommendCount() { return recommendCount; }

    public void setRecommendCount(int recommendCount) { this.recommendCount = recommendCount; }
}

