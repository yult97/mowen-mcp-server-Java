#!/bin/bash

# 墨问 MCP 服务器启动脚本

echo "正在启动墨问 MCP 服务器..."

# 加载环境变量
if [ -f "../.env" ]; then
    echo "加载 .env 文件中的环境变量..."
    export $(grep -v '^#' ../.env | xargs)
else
    echo "警告: 未找到 .env 文件"
fi

# 检查 Java 版本
if ! command -v java &> /dev/null; then
    echo "错误: 未找到 Java，请确保已安装 Java 17+"
    exit 1
fi

# 检查 JAR 文件是否存在
JAR_FILE="../target/mowen-mcp-server-java-1.0.0.jar"
if [ ! -f "$JAR_FILE" ]; then
    echo "JAR 文件不存在，正在编译项目..."
    cd .. && mvn clean package -DskipTests && cd scripts
    if [ $? -ne 0 ]; then
        echo "编译失败，请检查项目配置"
        exit 1
    fi
fi

# 检查环境变量
if [ -z "$MOWEN_API_KEY" ]; then
    echo "错误: 未设置 MOWEN_API_KEY 环境变量"
    echo "请在 .env 文件中配置你的墨问 API 密钥"
    exit 1
fi

# 检查是否需要后台运行
DAEMON_MODE=false
for arg in "$@"; do
    if [ "$arg" = "--daemon" ] || [ "$arg" = "-d" ]; then
        DAEMON_MODE=true
        break
    fi
done

# 启动服务器
if [ "$DAEMON_MODE" = true ]; then
    echo "以后台模式启动服务器..."
    nohup java -jar "$JAR_FILE" --mcp --logging.level.cn.mowen.mcp=DEBUG --server.port=8080 > ../server.log 2>&1 &
    SERVER_PID=$!
    echo "服务器已在后台启动，PID: $SERVER_PID"
    echo "日志文件: ../server.log"
    echo "停止服务器: kill $SERVER_PID"
else
    echo "启动服务器..."
    java -jar "$JAR_FILE" --mcp --logging.level.cn.mowen.mcp=DEBUG --server.port=8080
fi