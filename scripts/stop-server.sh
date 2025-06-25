#!/bin/bash

# 墨问 MCP 服务器停止脚本

echo "正在停止墨问 MCP 服务器..."

# 查找运行中的服务器进程
PIDS=$(ps aux | grep "mowen-mcp-server-java" | grep -v grep | awk '{print $2}')

if [ -z "$PIDS" ]; then
    echo "未找到运行中的墨问 MCP 服务器进程"
    exit 0
fi

# 停止所有找到的进程
for PID in $PIDS; do
    echo "停止进程 PID: $PID"
    kill $PID
    
    # 等待进程结束
    sleep 2
    
    # 检查进程是否仍在运行
    if kill -0 $PID 2>/dev/null; then
        echo "强制停止进程 PID: $PID"
        kill -9 $PID
    fi
done

echo "墨问 MCP 服务器已停止"