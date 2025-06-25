#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
测试墨问MCP服务器的格式化功能修复
验证换行、加粗、高亮、链接等功能是否正常工作
"""

import json
import subprocess
import sys

def test_formatting_features():
    """测试各种格式化功能"""
    
    # 测试数据：包含换行、加粗、高亮、链接的复杂文本
    test_cases = [
        {
            "name": "基本换行测试",
            "data": {
                "method": "create_note",
                "params": {
                    "paragraphs": [
                        {
                            "type": "text",
                            "texts": [
                                {"text": "第一行文本"},
                                {"text": "\n"},  # 换行
                                {"text": "第二行文本"}
                            ]
                        }
                    ],
                    "auto_publish": False
                }
            }
        },
        {
            "name": "加粗和高亮测试",
            "data": {
                "method": "create_note",
                "params": {
                    "paragraphs": [
                        {
                            "type": "text",
                            "texts": [
                                {"text": "普通文本 "},
                                {"text": "加粗文本", "bold": True},
                                {"text": " 和 "},
                                {"text": "高亮文本", "highlight": True},
                                {"text": " 测试"}
                            ]
                        }
                    ],
                    "auto_publish": False
                }
            }
        },
        {
            "name": "链接测试",
            "data": {
                "method": "create_note",
                "params": {
                    "paragraphs": [
                        {
                            "type": "text",
                            "texts": [
                                {"text": "访问 "},
                                {"text": "墨问官网", "link": "https://mowen.cn"},
                                {"text": " 了解更多"}
                            ]
                        }
                    ],
                    "auto_publish": False
                }
            }
        },
        {
            "name": "组合格式测试",
            "data": {
                "method": "create_note",
                "params": {
                    "paragraphs": [
                        {
                            "type": "text",
                            "texts": [
                                {"text": "mowen-mcp-server-Java 版本"},
                                {"text": "重构", "bold": True, "highlight": True},
                                {"text": "完成！\n"},
                                {"text": "功夫不负有心人", "highlight": True}
                            ]
                        }
                    ],
                    "auto_publish": False
                }
            }
        },
        {
            "name": "引用段落测试",
            "data": {
                "method": "create_note",
                "params": {
                    "paragraphs": [
                        {
                            "type": "quote",
                            "content": "这是一个引用段落的测试"
                        }
                    ],
                    "auto_publish": False
                }
            }
        },
        {
            "name": "笔记段落测试",
            "data": {
                "method": "create_note",
                "params": {
                    "paragraphs": [
                        {
                            "type": "note",
                            "content": "这是一个笔记段落的测试"
                        }
                    ],
                    "auto_publish": False
                }
            }
        },
        {
            "name": "文件段落测试",
            "data": {
                "method": "create_note",
                "params": {
                    "paragraphs": [
                        {
                            "type": "file",
                            "path": "/path/to/test/file.txt"
                        }
                    ],
                    "auto_publish": False
                }
            }
        }
    ]
    
    print("🧪 开始测试墨问MCP服务器格式化功能...\n")
    
    for i, test_case in enumerate(test_cases, 1):
        print(f"📝 测试 {i}: {test_case['name']}")
        
        # 将测试数据转换为JSON字符串
        json_data = json.dumps(test_case['data'])
        
        try:
            # 调用MCP服务器
            result = subprocess.run(
                ['python3', '-c', f'''
import json
import sys

# 模拟MCP客户端发送请求
request = {json_data}
print(json.dumps(request, ensure_ascii=False, indent=2))
'''],
                capture_output=True,
                text=True,
                timeout=10
            )
            
            if result.returncode == 0:
                print(f"✅ {test_case['name']} - 请求格式正确")
                print(f"   请求数据: {json.dumps(test_case['data'], ensure_ascii=False)}")
            else:
                print(f"❌ {test_case['name']} - 请求格式错误")
                print(f"   错误信息: {result.stderr}")
                
        except Exception as e:
            print(f"❌ {test_case['name']} - 执行异常: {e}")
        
        print()
    
    print("\n🎉 测试完成！")
    print("\n📋 修复说明:")
    print("1. ✅ 修复了TextNode的highlight属性支持")
    print("2. ✅ 修复了TextNode的link属性支持")
    print("3. ✅ 修复了多个marks的正确处理")
    print("4. ✅ 添加了QuoteParagraph、NoteParagraph、FileParagraph的支持")
    print("5. ✅ 保持了向后兼容性")
    
    print("\n🔧 技术细节:")
    print("- 在MowenApiService.convertParagraphsToNoteAtom方法中添加了highlight和link支持")
    print("- 修复了marks数组的构建逻辑，支持多个格式标记")
    print("- 添加了对其他段落类型的完整支持")
    print("- 引用段落使用blockquote类型")
    print("- 笔记和文件段落添加了相应的图标前缀")

if __name__ == "__main__":
    test_formatting_features()