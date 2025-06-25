package cn.mowen.mcp;

import cn.mowen.mcp.server.McpServer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 墨问MCP服务器主应用类
 * 
 * 基于Spring AI框架的墨问笔记MCP服务器，支持模型上下文协议(MCP)与墨问笔记软件交互。
 * 提供以下核心功能：
 * 1. 创建笔记（统一富文本格式）
 * 2. 编辑笔记（统一富文本格式）
 * 3. 文件上传（图片、音频、PDF）
 * 4. 设置笔记权限
 * 5. 重置API密钥
 * 
 * @author 江湖中人
 * @version 1.0.0
 */
@SpringBootApplication
@EnableConfigurationProperties
public class MowenMcpServerApplication {

    public static void main(String[] args) {
        // 检查是否有--mcp参数，如果有则启动MCP服务器
        boolean mcpMode = false;
        for (String arg : args) {
            if ("--mcp".equals(arg)) {
                mcpMode = true;
                break;
            }
        }
        
        if (mcpMode) {
            // MCP模式：启动MCP协议服务器
            System.setProperty("spring.main.web-application-type", "none");
            ConfigurableApplicationContext context = SpringApplication.run(MowenMcpServerApplication.class, args);
            McpServer mcpServer = context.getBean(McpServer.class);
            mcpServer.start();
        } else {
            // HTTP模式：启动Web服务器（用于测试和调试）
            SpringApplication.run(MowenMcpServerApplication.class, args);
        }
    }
}