package cn.mowen.mcp.server;

import cn.mowen.mcp.model.NoteModels;
import cn.mowen.mcp.service.MowenApiService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.*;

/**
 * MCP协议服务器实现
 * 通过标准输入输出进行JSON-RPC通信
 */
@Component
public class McpServer {
    
    private static final Logger logger = LoggerFactory.getLogger(McpServer.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Autowired
    private MowenApiService mowenApiService;
    
    private BufferedReader reader;
    private PrintWriter writer;
    
    public void start() {
        logger.info("🚀 启动墨问MCP服务器...");
        
        reader = new BufferedReader(new InputStreamReader(System.in));
        writer = new PrintWriter(System.out, true);
        
        try {
            // 检查是否有可用的输入流
            if (System.in.available() == 0 && !isInputStreamAvailable()) {
                logger.info("检测到后台运行模式，MCP服务器将保持运行状态...");
                // 在后台模式下，保持线程运行
                while (true) {
                    try {
                        Thread.sleep(1000); // 每秒检查一次
                    } catch (InterruptedException e) {
                        logger.info("MCP服务器收到中断信号，正在关闭...");
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                return;
            }
            
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                
                try {
                    JsonNode request = objectMapper.readTree(line);
                    JsonNode response = handleRequest(request);
                    
                    if (response != null) {
                        writer.println(objectMapper.writeValueAsString(response));
                        writer.flush();
                    }
                } catch (Exception e) {
                    logger.error("处理请求时发生错误: {}", e.getMessage(), e);
                    JsonNode errorResponse = createErrorResponse(null, -32603, "Internal error", e.getMessage());
                    writer.println(objectMapper.writeValueAsString(errorResponse));
                    writer.flush();
                }
            }
        } catch (IOException e) {
            logger.error("读取输入时发生错误: {}", e.getMessage(), e);
        }
    }
    
    private boolean isInputStreamAvailable() {
        try {
            return System.in.available() > 0;
        } catch (IOException e) {
            return false;
        }
    }
    
    private JsonNode handleRequest(JsonNode request) {
        String method = request.path("method").asText();
        JsonNode params = request.path("params");
        JsonNode id = request.path("id");
        
        logger.debug("收到MCP请求: method={}, id={}", method, id.asText());
        
        try {
            switch (method) {
                case "initialize":
                    return handleInitialize(id, params);
                case "tools/list":
                    return handleToolsList(id);
                case "tools/call":
                    return handleToolsCall(id, params);
                case "notifications/initialized":
                    // 初始化完成通知，无需响应
                    return null;
                default:
                    return createErrorResponse(id, -32601, "Method not found", "未知的方法: " + method);
            }
        } catch (Exception e) {
            logger.error("处理方法 {} 时发生错误: {}", method, e.getMessage(), e);
            return createErrorResponse(id, -32603, "Internal error", e.getMessage());
        }
    }
    
    private JsonNode handleInitialize(JsonNode id, JsonNode params) {
        logger.info("🔧 MCP初始化请求");
        
        ObjectNode result = objectMapper.createObjectNode();
        result.put("protocolVersion", "2024-11-05");
        
        ObjectNode capabilities = objectMapper.createObjectNode();
        ObjectNode tools = objectMapper.createObjectNode();
        tools.put("listChanged", false);
        capabilities.set("tools", tools);
        result.set("capabilities", capabilities);
        
        ObjectNode serverInfo = objectMapper.createObjectNode();
        serverInfo.put("name", "mowen-mcp-server-java");
        serverInfo.put("version", "1.0.0");
        result.set("serverInfo", serverInfo);
        
        return createSuccessResponse(id, result);
    }
    
    private JsonNode handleToolsList(JsonNode id) {
        logger.info("🔧 MCP工具列表请求");
        
        ArrayNode tools = objectMapper.createArrayNode();
        
        // 1. create_note 工具
        tools.add(createCreateNoteTool());
        
        // 2. edit_note 工具
        tools.add(createEditNoteTool());
        
        // 3. set_note_privacy 工具
        tools.add(createSetNotePrivacyTool());
        
        // 4. upload_local_file 工具
        tools.add(createUploadLocalFileTool());
        
        // 5. upload_url_file 工具
        tools.add(createUploadUrlFileTool());
        
        // 6. reset_api_key 工具
        tools.add(createResetApiKeyTool());
        
        ObjectNode result = objectMapper.createObjectNode();
        result.set("tools", tools);
        
        return createSuccessResponse(id, result);
    }
    
    private JsonNode handleToolsCall(JsonNode id, JsonNode params) {
        String toolName = params.path("name").asText();
        JsonNode arguments = params.path("arguments");
        
        logger.info("🔧 MCP工具调用: {}", toolName);
        
        try {
            switch (toolName) {
                case "create_note":
                    return handleCreateNote(id, arguments);
                case "edit_note":
                    return handleEditNote(id, arguments);
                case "set_note_privacy":
                    return handleSetNotePrivacy(id, arguments);
                case "upload_local_file":
                    return handleUploadLocalFile(id, arguments);
                case "upload_url_file":
                    return handleUploadUrlFile(id, arguments);
                case "reset_api_key":
                    return handleResetApiKey(id, arguments);
                default:
                    return createErrorResponse(id, -32601, "Tool not found", "未知的工具: " + toolName);
            }
        } catch (Exception e) {
            logger.error("调用工具 {} 时发生错误: {}", toolName, e.getMessage(), e);
            return createErrorResponse(id, -32603, "Tool execution error", e.getMessage());
        }
    }
    
    private JsonNode handleCreateNote(JsonNode id, JsonNode arguments) {
        try {
            // 解析参数
            List<Map<String, Object>> paragraphMaps = objectMapper.convertValue(
                arguments.path("paragraphs"), 
                objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class)
            );
            
            // 转换为Paragraph对象列表
            List<NoteModels.Paragraph> paragraphs = new ArrayList<>();
            for (Map<String, Object> paragraphMap : paragraphMaps) {
                String type = (String) paragraphMap.get("type");
                
                // 创建一个新的Map，移除type字段以避免Jackson转换错误
                Map<String, Object> cleanParagraphMap = new HashMap<>(paragraphMap);
                cleanParagraphMap.remove("type");
                
                if ("quote".equals(type)) {
                    NoteModels.QuoteParagraph quoteParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.QuoteParagraph.class);
                    paragraphs.add(quoteParagraph);
                } else if ("note".equals(type)) {
                    NoteModels.NoteParagraph noteParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.NoteParagraph.class);
                    paragraphs.add(noteParagraph);
                } else if ("file".equals(type)) {
                    NoteModels.FileParagraph fileParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.FileParagraph.class);
                    paragraphs.add(fileParagraph);
                } else {
                    // 默认为文本段落
                    NoteModels.TextParagraph textParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.TextParagraph.class);
                    paragraphs.add(textParagraph);
                }
            }
            
            boolean autoPublish = arguments.path("auto_publish").asBoolean(false);
            
            List<String> tags = new ArrayList<>();
            if (arguments.has("tags") && arguments.get("tags").isArray()) {
                for (JsonNode tag : arguments.get("tags")) {
                    tags.add(tag.asText());
                }
            }
            
            // 创建请求对象
            NoteModels.CreateNoteRequest request = new NoteModels.CreateNoteRequest();
            request.setParagraphs(paragraphs);
            request.setAutoPublish(autoPublish);
            request.setTags(tags);
            
            // 调用服务
            NoteModels.ApiResponse<Map<String, Object>> apiResponse = mowenApiService.createNote(request).block();
            
            // 构建响应
            ArrayNode content = objectMapper.createArrayNode();
            ObjectNode textContent = objectMapper.createObjectNode();
            textContent.put("type", "text");
            
            if (apiResponse != null && apiResponse.getData() != null && apiResponse.getData().containsKey("noteId")) {
                String noteId = (String) apiResponse.getData().get("noteId");
                textContent.put("text", "✅ 笔记创建成功! 笔记ID: " + noteId);
            } else {
                String errorMsg = "未知错误";
                if (apiResponse != null) {
                    if (apiResponse.getMessage() != null && !apiResponse.getMessage().isEmpty()) {
                        errorMsg = apiResponse.getMessage();
                    } else if (apiResponse.getReason() != null && !apiResponse.getReason().isEmpty()) {
                        errorMsg = apiResponse.getReason();
                    }
                }
                textContent.put("text", "❌ 笔记创建失败: " + errorMsg);
            }
            
            content.add(textContent);
            
            ObjectNode toolResult = objectMapper.createObjectNode();
            toolResult.set("content", content);
            toolResult.put("isError", false);
            
            return createSuccessResponse(id, toolResult);
            
        } catch (Exception e) {
            logger.error("创建笔记时发生错误: {}", e.getMessage(), e);
            
            ArrayNode content = objectMapper.createArrayNode();
            ObjectNode textContent = objectMapper.createObjectNode();
            textContent.put("type", "text");
            textContent.put("text", "❌ 创建笔记时发生错误: " + e.getMessage());
            content.add(textContent);
            
            ObjectNode toolResult = objectMapper.createObjectNode();
            toolResult.set("content", content);
            toolResult.put("isError", true);
            
            return createSuccessResponse(id, toolResult);
        }
    }
    
    private JsonNode createSuccessResponse(JsonNode id, JsonNode result) {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        response.set("id", id);
        response.set("result", result);
        return response;
    }
    
    private JsonNode createErrorResponse(JsonNode id, int code, String message, String data) {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        response.set("id", id);
        
        ObjectNode error = objectMapper.createObjectNode();
        error.put("code", code);
        error.put("message", message);
        if (data != null) {
            error.put("data", data);
        }
        response.set("error", error);
        
        return response;
    }
    
    // ==================== 工具定义方法 ====================
    
    private ObjectNode createCreateNoteTool() {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("name", "create_note");
        tool.put("description", "创建墨问笔记，支持富文本格式、文件上传、标签和权限设置");
        
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        
        ObjectNode properties = objectMapper.createObjectNode();
        
        // paragraphs 参数
        ObjectNode paragraphsProperty = objectMapper.createObjectNode();
        paragraphsProperty.put("type", "array");
        paragraphsProperty.put("description", "笔记段落列表，支持多种类型：\n" +
            "1. 普通段落: {\"texts\": [{\"text\": \"内容\", \"bold\": true, \"highlight\": true, \"link\": \"url\"}]}\n" +
            "2. 引用段落: {\"type\": \"quote\", \"texts\": [...]}\n" +
            "3. 内链笔记: {\"type\": \"note\", \"note_id\": \"笔记ID\"}\n" +
            "4. 文件段落: {\"type\": \"file\", \"file_type\": \"image/audio/pdf\", \"source_type\": \"local/url\", \"source_path\": \"路径\", \"metadata\": {...}}\n" +
            "支持的文件类型：图片(.gif,.jpeg,.jpg,.png,.webp,最大50MB)、音频(.mp3,.mp4,.m4a,最大200MB)、PDF(.pdf,最大100MB)");
        properties.set("paragraphs", paragraphsProperty);
        
        // auto_publish 参数
        ObjectNode autoPublishProperty = objectMapper.createObjectNode();
        autoPublishProperty.put("type", "boolean");
        autoPublishProperty.put("description", "是否自动发布笔记");
        autoPublishProperty.put("default", false);
        properties.set("auto_publish", autoPublishProperty);
        
        // tags 参数
        ObjectNode tagsProperty = objectMapper.createObjectNode();
        tagsProperty.put("type", "array");
        tagsProperty.put("description", "笔记标签列表");
        ObjectNode tagsItems = objectMapper.createObjectNode();
        tagsItems.put("type", "string");
        tagsProperty.set("items", tagsItems);
        properties.set("tags", tagsProperty);
        
        schema.set("properties", properties);
        
        ArrayNode required = objectMapper.createArrayNode();
        required.add("paragraphs");
        schema.set("required", required);
        
        tool.set("inputSchema", schema);
        return tool;
    }
    
    private ObjectNode createEditNoteTool() {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("name", "edit_note");
        tool.put("description", "编辑现有的墨问笔记，完全替换笔记内容");
        
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        
        ObjectNode properties = objectMapper.createObjectNode();
        
        // note_id 参数
        ObjectNode noteIdProperty = objectMapper.createObjectNode();
        noteIdProperty.put("type", "string");
        noteIdProperty.put("description", "要编辑的笔记ID");
        properties.set("note_id", noteIdProperty);
        
        // paragraphs 参数
        ObjectNode paragraphsProperty = objectMapper.createObjectNode();
        paragraphsProperty.put("type", "array");
        paragraphsProperty.put("description", "新的笔记段落列表，支持多种类型：\n" +
            "1. 普通段落: {\"texts\": [{\"text\": \"内容\", \"bold\": true, \"highlight\": true, \"link\": \"url\"}]}\n" +
            "2. 引用段落: {\"type\": \"quote\", \"texts\": [...]}\n" +
            "3. 内链笔记: {\"type\": \"note\", \"note_id\": \"笔记ID\"}\n" +
            "4. 文件段落: {\"type\": \"file\", \"file_type\": \"image/audio/pdf\", \"source_type\": \"local/url\", \"source_path\": \"路径\", \"metadata\": {...}}\n" +
            "支持的文件类型：图片(.gif,.jpeg,.jpg,.png,.webp,最大50MB)、音频(.mp3,.mp4,.m4a,最大200MB)、PDF(.pdf,最大100MB)");
        properties.set("paragraphs", paragraphsProperty);
        
        // tags 参数
        ObjectNode tagsProperty = objectMapper.createObjectNode();
        tagsProperty.put("type", "array");
        tagsProperty.put("description", "笔记标签列表");
        ObjectNode tagsItems = objectMapper.createObjectNode();
        tagsItems.put("type", "string");
        tagsProperty.set("items", tagsItems);
        properties.set("tags", tagsProperty);
        
        schema.set("properties", properties);
        
        ArrayNode required = objectMapper.createArrayNode();
        required.add("note_id");
        required.add("paragraphs");
        schema.set("required", required);
        
        tool.set("inputSchema", schema);
        return tool;
    }
    
    private ObjectNode createSetNotePrivacyTool() {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("name", "set_note_privacy");
        tool.put("description", "设置笔记的隐私权限（公开、私有或规则公开）");
        
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        
        ObjectNode properties = objectMapper.createObjectNode();
        
        // note_id 参数
        ObjectNode noteIdProperty = objectMapper.createObjectNode();
        noteIdProperty.put("type", "string");
        noteIdProperty.put("description", "笔记ID");
        properties.set("note_id", noteIdProperty);
        
        // privacy_type 参数
        ObjectNode privacyTypeProperty = objectMapper.createObjectNode();
        privacyTypeProperty.put("type", "string");
        privacyTypeProperty.put("description", "隐私类型：public(公开)、private(私有)、rule_public(规则公开)");
        ArrayNode enumValues = objectMapper.createArrayNode();
        enumValues.add("public");
        enumValues.add("private");
        enumValues.add("rule_public");
        privacyTypeProperty.set("enum", enumValues);
        properties.set("privacy_type", privacyTypeProperty);
        
        schema.set("properties", properties);
        
        ArrayNode required = objectMapper.createArrayNode();
        required.add("note_id");
        required.add("privacy_type");
        schema.set("required", required);
        
        tool.set("inputSchema", schema);
        return tool;
    }
    
    private ObjectNode createUploadLocalFileTool() {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("name", "upload_local_file");
        tool.put("description", "上传本地文件到墨问笔记（支持图片、音频、PDF）");
        
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        
        ObjectNode properties = objectMapper.createObjectNode();
        
        // file_path 参数
        ObjectNode filePathProperty = objectMapper.createObjectNode();
        filePathProperty.put("type", "string");
        filePathProperty.put("description", "本地文件路径");
        properties.set("file_path", filePathProperty);
        
        // file_type 参数
        ObjectNode fileTypeProperty = objectMapper.createObjectNode();
        fileTypeProperty.put("type", "string");
        fileTypeProperty.put("description", "文件类型：image(图片)、audio(音频)、pdf(PDF文档)");
        ArrayNode enumValues = objectMapper.createArrayNode();
        enumValues.add("image");
        enumValues.add("audio");
        enumValues.add("pdf");
        fileTypeProperty.set("enum", enumValues);
        properties.set("file_type", fileTypeProperty);
        
        // file_name 参数（可选）
        ObjectNode fileNameProperty = objectMapper.createObjectNode();
        fileNameProperty.put("type", "string");
        fileNameProperty.put("description", "自定义文件名（可选）");
        properties.set("file_name", fileNameProperty);
        
        schema.set("properties", properties);
        
        ArrayNode required = objectMapper.createArrayNode();
        required.add("file_path");
        required.add("file_type");
        schema.set("required", required);
        
        tool.set("inputSchema", schema);
        return tool;
    }
    
    private ObjectNode createUploadUrlFileTool() {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("name", "upload_url_file");
        tool.put("description", "通过URL上传文件到墨问笔记（支持图片、音频、PDF）");
        
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        
        ObjectNode properties = objectMapper.createObjectNode();
        
        // url 参数
        ObjectNode urlProperty = objectMapper.createObjectNode();
        urlProperty.put("type", "string");
        urlProperty.put("description", "文件URL地址");
        properties.set("url", urlProperty);
        
        // file_type 参数
        ObjectNode fileTypeProperty = objectMapper.createObjectNode();
        fileTypeProperty.put("type", "string");
        fileTypeProperty.put("description", "文件类型：image(图片)、audio(音频)、pdf(PDF文档)");
        ArrayNode enumValues = objectMapper.createArrayNode();
        enumValues.add("image");
        enumValues.add("audio");
        enumValues.add("pdf");
        fileTypeProperty.set("enum", enumValues);
        properties.set("file_type", fileTypeProperty);
        
        // file_name 参数（可选）
        ObjectNode fileNameProperty = objectMapper.createObjectNode();
        fileNameProperty.put("type", "string");
        fileNameProperty.put("description", "自定义文件名（可选）");
        properties.set("file_name", fileNameProperty);
        
        schema.set("properties", properties);
        
        ArrayNode required = objectMapper.createArrayNode();
        required.add("url");
        required.add("file_type");
        schema.set("required", required);
        
        tool.set("inputSchema", schema);
        return tool;
    }
    
    private ObjectNode createResetApiKeyTool() {
        ObjectNode tool = objectMapper.createObjectNode();
        tool.put("name", "reset_api_key");
        tool.put("description", "重置墨问API密钥");
        
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        schema.put("properties", objectMapper.createObjectNode());
        schema.set("required", objectMapper.createArrayNode());
        
        tool.set("inputSchema", schema);
        return tool;
    }
    
    // ==================== 工具处理方法 ====================
    
    private JsonNode handleEditNote(JsonNode id, JsonNode arguments) {
        try {
            String noteId = arguments.path("note_id").asText();
            
            // 解析段落
            List<Map<String, Object>> paragraphMaps = objectMapper.convertValue(
                arguments.path("paragraphs"), 
                objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class)
            );
            
            List<NoteModels.Paragraph> paragraphs = new ArrayList<>();
            for (Map<String, Object> paragraphMap : paragraphMaps) {
                String type = (String) paragraphMap.get("type");
                
                // 创建一个新的Map，移除type字段以避免Jackson转换错误
                Map<String, Object> cleanParagraphMap = new HashMap<>(paragraphMap);
                cleanParagraphMap.remove("type");
                
                if ("quote".equals(type)) {
                    NoteModels.QuoteParagraph quoteParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.QuoteParagraph.class);
                    paragraphs.add(quoteParagraph);
                } else if ("note".equals(type)) {
                    NoteModels.NoteParagraph noteParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.NoteParagraph.class);
                    paragraphs.add(noteParagraph);
                } else if ("file".equals(type)) {
                    NoteModels.FileParagraph fileParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.FileParagraph.class);
                    paragraphs.add(fileParagraph);
                } else {
                    // 默认为文本段落
                    NoteModels.TextParagraph textParagraph = objectMapper.convertValue(cleanParagraphMap, NoteModels.TextParagraph.class);
                    paragraphs.add(textParagraph);
                }
            }
            
            List<String> tags = new ArrayList<>();
            if (arguments.has("tags") && arguments.get("tags").isArray()) {
                for (JsonNode tag : arguments.get("tags")) {
                    tags.add(tag.asText());
                }
            }
            
            // 创建请求对象
             NoteModels.EditNoteRequest request = new NoteModels.EditNoteRequest();
             request.setNoteId(noteId);
             request.setParagraphs(paragraphs);
             // EditNoteRequest 不支持tags字段，tags功能需要单独实现
            
            // 调用服务
            NoteModels.ApiResponse<Map<String, Object>> apiResponse = mowenApiService.editNote(request).block();
            
            // 构建响应
            ArrayNode content = objectMapper.createArrayNode();
            ObjectNode textContent = objectMapper.createObjectNode();
            textContent.put("type", "text");
            
            if (apiResponse != null && apiResponse.getCode() == 200) {
                textContent.put("text", "✅ 笔记编辑成功! 笔记ID: " + noteId);
            } else {
                String errorMsg = "未知错误";
                if (apiResponse != null) {
                    if (apiResponse.getMessage() != null && !apiResponse.getMessage().isEmpty()) {
                        errorMsg = apiResponse.getMessage();
                    } else if (apiResponse.getReason() != null && !apiResponse.getReason().isEmpty()) {
                        errorMsg = apiResponse.getReason();
                    }
                }
                textContent.put("text", "❌ 笔记编辑失败: " + errorMsg);
            }
            
            content.add(textContent);
            
            ObjectNode toolResult = objectMapper.createObjectNode();
            toolResult.set("content", content);
            toolResult.put("isError", false);
            
            return createSuccessResponse(id, toolResult);
            
        } catch (Exception e) {
            logger.error("编辑笔记时发生错误: {}", e.getMessage(), e);
            return createErrorToolResult(id, "编辑笔记时发生错误: " + e.getMessage());
        }
    }
    
    private JsonNode handleSetNotePrivacy(JsonNode id, JsonNode arguments) {
        try {
            String noteId = arguments.path("note_id").asText();
            String privacyType = arguments.path("privacy_type").asText();
            
            // 创建请求对象
            NoteModels.SetNotePrivacyRequest request = new NoteModels.SetNotePrivacyRequest();
            request.setNoteId(noteId);
            request.setPrivacyType(privacyType);
            
            // 调用服务
            NoteModels.ApiResponse<Map<String, Object>> apiResponse = mowenApiService.setNotePrivacy(request).block();
            
            // 构建响应
            ArrayNode content = objectMapper.createArrayNode();
            ObjectNode textContent = objectMapper.createObjectNode();
            textContent.put("type", "text");
            
            if (apiResponse != null && apiResponse.getCode() == 200) {
                textContent.put("text", "✅ 笔记隐私设置成功! 笔记ID: " + noteId + ", 隐私类型: " + privacyType);
            } else {
                String errorMsg = "未知错误";
                if (apiResponse != null) {
                    if (apiResponse.getMessage() != null && !apiResponse.getMessage().isEmpty()) {
                        errorMsg = apiResponse.getMessage();
                    } else if (apiResponse.getReason() != null && !apiResponse.getReason().isEmpty()) {
                        errorMsg = apiResponse.getReason();
                    }
                }
                textContent.put("text", "❌ 笔记隐私设置失败: " + errorMsg);
            }
            
            content.add(textContent);
            
            ObjectNode toolResult = objectMapper.createObjectNode();
            toolResult.set("content", content);
            toolResult.put("isError", false);
            
            return createSuccessResponse(id, toolResult);
            
        } catch (Exception e) {
            logger.error("设置笔记隐私时发生错误: {}", e.getMessage(), e);
            return createErrorToolResult(id, "设置笔记隐私时发生错误: " + e.getMessage());
        }
    }
    
    private JsonNode handleUploadLocalFile(JsonNode id, JsonNode arguments) {
        try {
            String filePath = arguments.path("file_path").asText();
            String fileType = arguments.path("file_type").asText();
            String fileName = arguments.path("file_name").asText("");
            
            int fileTypeInt = getFileTypeInt(fileType);
            if (fileTypeInt == -1) {
                return createErrorToolResult(id, "不支持的文件类型: " + fileType);
            }
            
            String actualFileName = fileName.isEmpty() ? extractFileName(filePath) : fileName;
            
            // 调用服务
             NoteModels.UploadAuthInfo authInfo = mowenApiService.getUploadAuth(fileTypeInt, actualFileName).block();
             Map<String, Object> uploadResult = mowenApiService.uploadLocalFile(authInfo, filePath).block();
            
            // 构建响应
            ArrayNode content = objectMapper.createArrayNode();
            ObjectNode textContent = objectMapper.createObjectNode();
            textContent.put("type", "text");
            textContent.put("text", "✅ 文件上传成功! 文件路径: " + filePath);
            content.add(textContent);
            
            ObjectNode toolResult = objectMapper.createObjectNode();
            toolResult.set("content", content);
            toolResult.put("isError", false);
            
            return createSuccessResponse(id, toolResult);
            
        } catch (Exception e) {
            logger.error("上传本地文件时发生错误: {}", e.getMessage(), e);
            return createErrorToolResult(id, "上传本地文件时发生错误: " + e.getMessage());
        }
    }
    
    private JsonNode handleUploadUrlFile(JsonNode id, JsonNode arguments) {
        try {
            String url = arguments.path("url").asText();
            String fileType = arguments.path("file_type").asText();
            String fileName = arguments.path("file_name").asText("");
            
            int fileTypeInt = getFileTypeInt(fileType);
            if (fileTypeInt == -1) {
                return createErrorToolResult(id, "不支持的文件类型: " + fileType);
            }
            
            // 调用服务
            Map<String, Object> uploadResult = mowenApiService.uploadUrlFile(fileTypeInt, url, fileName).block();
            
            // 构建响应
            ArrayNode content = objectMapper.createArrayNode();
            ObjectNode textContent = objectMapper.createObjectNode();
            textContent.put("type", "text");
            textContent.put("text", "✅ 文件上传成功! URL: " + url);
            content.add(textContent);
            
            ObjectNode toolResult = objectMapper.createObjectNode();
            toolResult.set("content", content);
            toolResult.put("isError", false);
            
            return createSuccessResponse(id, toolResult);
            
        } catch (Exception e) {
            logger.error("通过URL上传文件时发生错误: {}", e.getMessage(), e);
            return createErrorToolResult(id, "通过URL上传文件时发生错误: " + e.getMessage());
        }
    }
    
    private JsonNode handleResetApiKey(JsonNode id, JsonNode arguments) {
        try {
            // 调用服务
            NoteModels.ApiResponse<Map<String, Object>> apiResponse = mowenApiService.resetApiKey().block();
            
            // 构建响应
            ArrayNode content = objectMapper.createArrayNode();
            ObjectNode textContent = objectMapper.createObjectNode();
            textContent.put("type", "text");
            
            if (apiResponse != null && apiResponse.getCode() == 200) {
                textContent.put("text", "✅ API密钥重置成功!");
            } else {
                String errorMsg = "未知错误";
                if (apiResponse != null) {
                    if (apiResponse.getMessage() != null && !apiResponse.getMessage().isEmpty()) {
                        errorMsg = apiResponse.getMessage();
                    } else if (apiResponse.getReason() != null && !apiResponse.getReason().isEmpty()) {
                        errorMsg = apiResponse.getReason();
                    }
                }
                textContent.put("text", "❌ API密钥重置失败: " + errorMsg);
            }
            
            content.add(textContent);
            
            ObjectNode toolResult = objectMapper.createObjectNode();
            toolResult.set("content", content);
            toolResult.put("isError", false);
            
            return createSuccessResponse(id, toolResult);
            
        } catch (Exception e) {
            logger.error("重置API密钥时发生错误: {}", e.getMessage(), e);
            return createErrorToolResult(id, "重置API密钥时发生错误: " + e.getMessage());
        }
    }
    
    // ==================== 辅助方法 ====================
    
    private JsonNode createErrorToolResult(JsonNode id, String errorMessage) {
        ArrayNode content = objectMapper.createArrayNode();
        ObjectNode textContent = objectMapper.createObjectNode();
        textContent.put("type", "text");
        textContent.put("text", "❌ " + errorMessage);
        content.add(textContent);
        
        ObjectNode toolResult = objectMapper.createObjectNode();
        toolResult.set("content", content);
        toolResult.put("isError", true);
        
        return createSuccessResponse(id, toolResult);
    }
    
    private int getFileTypeInt(String fileType) {
        switch (fileType.toLowerCase()) {
            case "image":
                return 1;
            case "audio":
                return 2;
            case "pdf":
                return 3;
            default:
                return -1;
        }
    }
    
    private String extractFileName(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return "unknown";
        }
        int lastSlash = filePath.lastIndexOf('/');
        if (lastSlash == -1) {
            lastSlash = filePath.lastIndexOf('\\');
        }
        return lastSlash == -1 ? filePath : filePath.substring(lastSlash + 1);
    }
}