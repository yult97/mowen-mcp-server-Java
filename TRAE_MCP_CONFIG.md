# Trae AI MCP 配置指南

本文档详细说明如何在 Trae AI 中配置墨问 MCP 服务器。

## 前提条件

1. **Java 17+** - 确保系统已安装 Java 17 或更高版本
2. **墨问 Pro 会员** - API 功能仅对 Pro 会员开放
3. **墨问 API 密钥** - 在墨问小程序中获取

## 步骤 1: 编译项目

```bash
cd /Users/yubobo/Documents/traeProject/mowen-mcp-server-Java
mvn clean package -DskipTests
```

## 步骤 2: 设置环境变量

### 方法 1: 系统环境变量

```bash
# macOS/Linux
export MOWEN_API_KEY="你的墨问API密钥"

# Windows PowerShell
$env:MOWEN_API_KEY="你的墨问API密钥"
```

### 方法 2: .env 文件

在项目根目录创建 `.env` 文件：

```env
MOWEN_API_KEY=你的墨问API密钥
```

## 步骤 3: Trae AI MCP 配置

在 Trae AI 的设置中，添加以下 MCP 服务器配置：

```json
{
  "mcpServers": {
    "mowen-mcp-server-java": {
      "command": "java",
      "args": [
        "-jar",
        "/Users/yubobo/Documents/traeProject/mowen-mcp-server-Java/target/mowen-mcp-server-java-1.0.0.jar"
      ],
      "env": {
        "MOWEN_API_KEY": "${env:MOWEN_API_KEY}",
        "SERVER_PORT": "8080"
      }
    }
  }
}
```

### 配置说明

- `command`: 使用 `java` 命令启动
- `args`: 指向编译生成的 JAR 文件的绝对路径
- `env.MOWEN_API_KEY`: 从环境变量读取 API 密钥
- `env.SERVER_PORT`: 可选，指定服务端口（默认 8080）

## 步骤 4: 验证配置

### 方法 1: 使用启动脚本

```bash
./scripts/start-server.sh
```

### 方法 2: 直接运行

```bash
java -jar target/mowen-mcp-server-java-1.0.0.jar
```

### 验证服务

服务启动后，可以通过以下端点验证：

```bash
# 健康检查
curl http://localhost:8080/actuator/health

# 工具列表
curl http://localhost:8080/mcp/tools

# 应用信息
curl http://localhost:8080/actuator/info
```

## 可用工具

配置成功后，在 Trae AI 中可以使用以下墨问笔记工具：

1. **create_note** - 创建新笔记
2. **edit_note** - 编辑现有笔记
3. **set_note_privacy** - 设置笔记隐私权限
4. **upload_local_file** - 上传本地文件
5. **upload_url_file** - 通过 URL 上传文件
6. **reset_api_key** - 重置 API 密钥

## 故障排除

### 常见问题

1. **Java 版本错误**
   ```
   错误: 未找到 Java，请确保已安装 Java 17+
   ```
   解决：安装 Java 17 或更高版本

2. **API 密钥未设置**
   ```
   警告: 未设置 MOWEN_API_KEY 环境变量
   ```
   解决：按照步骤 2 设置环境变量

3. **JAR 文件不存在**
   ```
   JAR 文件不存在，正在编译项目...
   ```
   解决：运行 `mvn clean package -DskipTests`

4. **端口冲突**
   ```
   Port 8080 was already in use
   ```
   解决：修改配置中的 `SERVER_PORT` 或停止占用端口的进程

### 日志查看

服务运行时的日志文件位置：
- 控制台输出：实时显示
- 文件日志：`logs/mowen-mcp-server.log`

### 调试模式

启用详细日志：

```bash
java -jar target/mowen-mcp-server-java-1.0.0.jar --spring.profiles.active=dev
```

## 高级配置

### 自定义配置

可以通过环境变量自定义更多配置：

```bash
export MOWEN_BASE_URL="https://open.mowen.cn"
export MOWEN_TIMEOUT="30"
export MOWEN_UPLOAD_TIMEOUT="300"
export MOWEN_ENABLE_DETAILED_LOGGING="true"
export SERVER_PORT="8080"
```

### Spring AI 集成

如需集成其他 AI 模型：

```bash
export OPENAI_API_KEY="你的OpenAI密钥"
export OPENAI_BASE_URL="https://api.openai.com"
export OPENAI_MODEL="gpt-3.5-turbo"
```

## 支持

如遇到问题，请检查：

1. [项目 README](README.md)
2. [墨问 API 文档](https://mowen.apifox.cn/)
3. 项目 Issues

---

**注意**: 请确保 API 密钥的安全，不要在公共代码库中提交真实的 API 密钥。