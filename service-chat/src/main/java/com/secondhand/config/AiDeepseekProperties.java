package com.secondhand.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * DeepSeek OpenAI 兼容接口配置，可由 Nacos（secondhand-service-chat.yml）覆盖。
 */
@ConfigurationProperties(prefix = "ai.deepseek")
public class AiDeepseekProperties {

    private boolean enabled = false;
    /** API Key，建议用环境变量 DEEPSEEK_API_KEY 注入，勿提交仓库 */
    private String apiKey = "";
    /** 例如 https://api.deepseek.com/v1 */
    private String baseUrl = "https://api.deepseek.com/v1";
    /**
     * 对话模型：deepseek-chat（普通对话，响应相对快）。
     * 勿使用 deepseek-reasoner：为推理模型，会输出思维链，明显更慢且不适合简单客服寒暄。
     */
    private String model = "deepseek-chat";
    private double temperature = 0.4;
    private int maxTokens = 600;
    private int timeoutMs = 15000;
    /** 流式 SSE 整次连接读超时（毫秒），通常应大于非流式 */
    private int streamTimeoutMs = 180000;
    /** 是否使用流式接口（首字更快）；为 false 时退回单次 complete */
    private boolean streamEnabled = true;
    /** 参与上下文的最近消息条数（双向合计，含本轮） */
    private int contextMessagePairs = 20;
    private String systemPrompt =
            "你是「闲人二手」平台的官方客服助手。只回答本平台功能、交易流程、聊天、评价、优惠券、账号与登录等问题。"
                    + "回答简洁、友好；不确定时说明并建议用户联系人工客服；不要编造订单状态或政策。";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public int getStreamTimeoutMs() {
        return streamTimeoutMs;
    }

    public void setStreamTimeoutMs(int streamTimeoutMs) {
        this.streamTimeoutMs = streamTimeoutMs;
    }

    public boolean isStreamEnabled() {
        return streamEnabled;
    }

    public void setStreamEnabled(boolean streamEnabled) {
        this.streamEnabled = streamEnabled;
    }

    public int getContextMessagePairs() {
        return contextMessagePairs;
    }

    public void setContextMessagePairs(int contextMessagePairs) {
        this.contextMessagePairs = contextMessagePairs;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }
}
