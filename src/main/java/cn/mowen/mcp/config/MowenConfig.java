package cn.mowen.mcp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * 墨问API配置类
 * 
 * 管理墨问API的相关配置信息，包括API密钥和基础URL。
 * 支持通过环境变量或配置文件进行配置。
 * 
 * @author 江湖中人
 * @version 1.0.0
 */
@Configuration
@ConfigurationProperties(prefix = "mowen")
@Validated
public class MowenConfig {

    /**
     * 墨问API密钥
     * 可通过环境变量 MOWEN_API_KEY 或配置文件设置
     */
    @NotBlank(message = "墨问API密钥不能为空，请设置 mowen.api-key 或环境变量 MOWEN_API_KEY")
    private String apiKey;

    /**
     * 墨问API基础URL
     * 默认为官方API地址
     */
    private String baseUrl = "https://open.mowen.cn";

    /**
     * 请求超时时间（秒）
     */
    private int timeout = 30;

    /**
     * 文件上传超时时间（秒）
     */
    private int uploadTimeout = 300;

    /**
     * 是否启用详细日志
     */
    private boolean enableDetailedLogging = true;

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

    public int getTimeout() {
        return timeout;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    public int getUploadTimeout() {
        return uploadTimeout;
    }

    public void setUploadTimeout(int uploadTimeout) {
        this.uploadTimeout = uploadTimeout;
    }

    public boolean isEnableDetailedLogging() {
        return enableDetailedLogging;
    }

    public void setEnableDetailedLogging(boolean enableDetailedLogging) {
        this.enableDetailedLogging = enableDetailedLogging;
    }

    /**
     * 验证配置是否有效
     * 
     * @return 配置是否有效
     */
    public boolean isValid() {
        return apiKey != null && !apiKey.trim().isEmpty();
    }

    /**
     * 获取配置错误信息
     * 
     * @return 错误信息
     */
    public String getErrorMessage() {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return "未设置墨问API密钥，请在配置文件中设置 mowen.api-key 或设置环境变量 MOWEN_API_KEY";
        }
        return "配置验证失败";
    }
}