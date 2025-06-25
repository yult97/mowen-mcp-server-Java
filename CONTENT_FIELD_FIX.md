# TextParagraph Content字段兼容性修复

## 问题描述

在调用MCP `create_note` 工具时，出现以下错误：

```
❌ 创建笔记时发生错误: Unrecognized field "content" (class cn.mowen.mcp.model.NoteModels$TextParagraph), not marked as ignorable (2 known properties: "type", "texts"])
```

## 问题原因

原始的 `TextParagraph` 类只支持 `texts` 字段（富文本节点列表），但用户在调用时使用了 `content` 字段（简单文本字符串），导致JSON反序列化失败。

## 修复方案

在 `TextParagraph` 类中添加了对 `content` 字段的兼容性支持：

### 修改的文件
- `src/main/java/cn/mowen/mcp/model/NoteModels.java`

### 添加的功能

1. **@JsonSetter("content")** 方法：
   - 接收 `content` 字段的字符串值
   - 自动转换为包含单个 `TextNode` 的 `texts` 列表

2. **@JsonIgnore getContent()** 方法：
   - 提供 `content` 字段的getter方法
   - 返回第一个 `TextNode` 的文本内容

## 使用方式

现在 `TextParagraph` 同时支持两种格式：

### 方式1：使用 content 字段（简单文本）

```json
{
  "paragraphs": [
    {
      "type": "text",
      "content": "mowen-mcp-server-Java 版本重构完成！"
    }
  ],
  "auto_publish": false,
  "tags": []
}
```

### 方式2：使用 texts 字段（富文本）

```json
{
  "paragraphs": [
    {
      "type": "text",
      "texts": [
        {
          "text": "mowen-mcp-server-Java 版本",
          "bold": false
        },
        {
          "text": "重构",
          "bold": true,
          "highlight": true
        },
        {
          "text": "完成！",
          "bold": false
        }
      ]
    }
  ],
  "auto_publish": false,
  "tags": []
}
```

## 兼容性说明

- ✅ **向后兼容**：原有的 `texts` 字段格式继续正常工作
- ✅ **向前兼容**：新增的 `content` 字段支持简化调用
- ✅ **自动转换**：`content` 字段会自动转换为标准的 `texts` 格式
- ✅ **富文本支持**：如需加粗、高亮等格式，请使用 `texts` 字段

## 测试验证

运行测试脚本验证修复效果：

```bash
python3 test_content_field.py
```

## 技术细节

### 添加的注解

```java
// 支持content字段的setter
@JsonSetter("content")
public void setContent(String content) {
    if (content != null && !content.trim().isEmpty()) {
        this.texts = List.of(new TextNode(content));
    }
}

// 支持content字段的getter（不序列化到JSON）
@JsonIgnore
public String getContent() {
    if (texts != null && !texts.isEmpty()) {
        return texts.get(0).getText();
    }
    return null;
}
```

### 导入的依赖

```java
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
```

## 修复验证

修复后，以下调用都能正常工作：

1. **原始错误的调用**（现在可以正常工作）：
   ```json
   {"type": "text", "content": "文本内容"}
   ```

2. **标准的调用**（继续正常工作）：
   ```json
   {"type": "text", "texts": [{"text": "文本内容"}]}
   ```

3. **富文本调用**（继续正常工作）：
   ```json
   {"type": "text", "texts": [{"text": "加粗文本", "bold": true}]}
   ```

## 总结

通过添加 `@JsonSetter("content")` 注解，成功解决了字段不识别的问题，同时保持了完全的向后兼容性。用户现在可以使用更简单的 `content` 字段格式，也可以继续使用功能完整的 `texts` 字段格式。