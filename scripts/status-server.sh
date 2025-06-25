#!/bin/bash

# 墨问 MCP 服务器状态检查脚本

echo "检查墨问 MCP 服务器状态..."
echo "================================"

# 查找运行中的服务器进程
PIDS=$(ps aux | grep "mowen-mcp-server-java" | grep -v grep)

if [ -z "$PIDS" ]; then
    echo "状态: 未运行"
    echo "没有找到运行中的墨问 MCP 服务器进程"
else
    echo "状态: 运行中"
    echo "运行中的进程:"
    echo "$PIDS" | while read line; do
        PID=$(echo $line | awk '{print $2}')
        CPU=$(echo $line | awk '{print $3}')
        MEM=$(echo $line | awk '{print $4}')
        START_TIME=$(echo $line | awk '{print $9}')
        echo "  PID: $PID, CPU: $CPU%, 内存: $MEM%, 启动时间: $START_TIME"
    done
    
    echo ""
    echo "端口占用情况:"
    lsof -i :8080 2>/dev/null || echo "  端口 8080 未被占用"
    
    echo ""
    echo "最近日志 (最后10行):"
    if [ -f "../server.log" ]; then
        tail -10 ../server.log
    else
        echo "  未找到 server.log 文件"
    fi
fi

echo "================================"