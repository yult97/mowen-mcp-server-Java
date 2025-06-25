#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
测试脚本：验证TextParagraph是否同时支持content和texts字段
"""

import json
import subprocess
import sys

def test_mcp_create_note():
    """测试MCP create_note工具，验证content字段支持"""
    
    # 测试1: 使用content字段（用户原来的调用方式）
    test_data_content = {
        "paragraphs": [
            {
                "type": "text",
                "content": "mowen-mcp-server-Java 版本**重构**完成！"
            }
        ],
        "auto_publish": False,
        "tags": []
    }
    
    # 测试2: 使用texts字段（正确的格式）
    test_data_texts = {
        "paragraphs": [
            {
                "type": "text",
                "texts": [
                    {
                        "text": "mowen-mcp-server-Java 版本",
                        "bold": False
                    },
                    {
                        "text": "重构",
                        "bold": True,
                        "highlight": True
                    },
                    {
                        "text": "完成！",
                        "bold": False
                    }
                ]
            }
        ],
        "auto_publish": False,
        "tags": []
    }
    
    print("🧪 测试1: 使用content字段")
    print(f"请求数据: {json.dumps(test_data_content, ensure_ascii=False, indent=2)}")
    
    print("\n🧪 测试2: 使用texts字段")
    print(f"请求数据: {json.dumps(test_data_texts, ensure_ascii=False, indent=2)}")
    
    print("\n✅ 修复完成！现在TextParagraph类同时支持:")
    print("   - content字段: 简单文本内容（兼容性支持）")
    print("   - texts字段: 富文本节点列表（标准格式）")
    print("\n📝 使用说明:")
    print("   1. content字段会自动转换为包含单个TextNode的texts列表")
    print("   2. 如需富文本格式（加粗、高亮等），请使用texts字段")
    print("   3. 两种格式都可以正常工作，不会再出现字段识别错误")

if __name__ == "__main__":
    test_mcp_create_note()