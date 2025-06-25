package cn.mowen.mcp.exception;

/**
 * 墨问API异常类
 * 
 * 用于封装墨问API调用过程中发生的各种异常情况，
 * 提供详细的错误信息和状态码，便于错误处理和调试。
 * 
 * @author 江湖中人
 * @version 1.0.0
 */
public class MowenApiException extends RuntimeException {

    /**
     * HTTP状态码
     */
    private final int statusCode;

    /**
     * 错误原因代码
     */
    private final String reason;

    /**
     * 错误详细信息
     */
    private final String errorMessage;

    /**
     * 原始响应内容
     */
    private final String responseText;

    /**
     * 构造函数
     * 
     * @param statusCode HTTP状态码
     * @param reason 错误原因代码
     * @param errorMessage 错误详细信息
     * @param responseText 原始响应内容
     */
    public MowenApiException(int statusCode, String reason, String errorMessage, String responseText) {
        super(String.format("墨问API调用失败 [%d] %s: %s", statusCode, reason, errorMessage));
        this.statusCode = statusCode;
        this.reason = reason;
        this.errorMessage = errorMessage;
        this.responseText = responseText;
    }

    /**
     * 构造函数（简化版）
     * 
     * @param statusCode HTTP状态码
     * @param message 错误信息
     */
    public MowenApiException(int statusCode, String message) {
        this(statusCode, "UNKNOWN", message, "");
    }

    /**
     * 构造函数（包含原因）
     * 
     * @param message 错误信息
     * @param cause 原始异常
     */
    public MowenApiException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 0;
        this.reason = "INTERNAL_ERROR";
        this.errorMessage = message;
        this.responseText = "";
    }

    /**
     * 获取HTTP状态码
     * 
     * @return HTTP状态码
     */
    public int getStatusCode() {
        return statusCode;
    }

    /**
     * 获取错误原因代码
     * 
     * @return 错误原因代码
     */
    public String getReason() {
        return reason;
    }

    /**
     * 获取错误详细信息
     * 
     * @return 错误详细信息
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * 获取原始响应内容
     * 
     * @return 原始响应内容
     */
    public String getResponseText() {
        return responseText;
    }

    /**
     * 判断是否为认证错误
     * 
     * @return 是否为认证错误
     */
    public boolean isAuthenticationError() {
        return "LOGIN".equals(reason) || statusCode == 401;
    }

    /**
     * 判断是否为参数错误
     * 
     * @return 是否为参数错误
     */
    public boolean isParameterError() {
        return "PARAMS".equals(reason) || statusCode == 400;
    }

    /**
     * 判断是否为权限错误
     * 
     * @return 是否为权限错误
     */
    public boolean isPermissionError() {
        return "PERM".equals(reason) || statusCode == 403;
    }

    /**
     * 判断是否为资源未找到错误
     * 
     * @return 是否为资源未找到错误
     */
    public boolean isNotFoundError() {
        return "NOT_FOUND".equals(reason) || statusCode == 404;
    }

    /**
     * 判断是否为频率限制错误
     * 
     * @return 是否为频率限制错误
     */
    public boolean isRateLimitError() {
        return "RATELIMIT".equals(reason) || statusCode == 429;
    }

    /**
     * 判断是否为服务器错误
     * 
     * @return 是否为服务器错误
     */
    public boolean isServerError() {
        return statusCode >= 500;
    }

    /**
     * 获取用户友好的错误信息
     * 
     * @return 用户友好的错误信息
     */
    public String getUserFriendlyMessage() {
        switch (reason) {
            case "LOGIN":
                return "认证失败，请检查API密钥是否正确或已过期";
            case "PARAMS":
                return "参数错误，请检查请求参数格式和内容";
            case "PERM":
                return "权限不足，无法访问该资源";
            case "NOT_FOUND":
                return "资源未找到，请检查资源ID是否正确";
            case "RATELIMIT":
                return "请求频率限制，请稍后重试";
            case "RISKY":
                return "风险请求，请求被安全策略拦截";
            case "BLOCKED":
                return "账户被封禁，请联系客服";
            case "Quota":
                return "配额不足，已达到API调用限制";
            default:
                if (isServerError()) {
                    return "服务器内部错误，请稍后重试";
                }
                return errorMessage != null ? errorMessage : "未知错误";
        }
    }

    @Override
    public String toString() {
        return String.format("MowenApiException{statusCode=%d, reason='%s', errorMessage='%s'}", 
                statusCode, reason, errorMessage);
    }
}