package cn.mowen.mcp.controller;

import cn.mowen.mcp.model.NoteModels;
import cn.mowen.mcp.service.MowenApiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
// Spring AI imports - 可选功能，如果需要AI集成请添加相应依赖
// import org.springframework.ai.chat.model.ChatModel;
// import org.springframework.ai.chat.model.ChatResponse;
// import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import jakarta.validation.Valid;
import java.util.*;

/**
 * MCP服务器控制器
 * 
 * 实现模型上下文协议(MCP)的工具接口，提供以下功能：
 * 1. 创建笔记工具
 * 2. 编辑笔记工具
 * 3. 设置笔记权限工具
 * 4. 重置API密钥工具
 * 5. 文件上传工具
 * 
 * 所有工具都遵循MCP协议规范，可以被支持MCP的AI客户端调用。
 * 
 * @author 江湖中人
 * @version 1.0.0
 */
@RestController
@RequestMapping("/mcp")
public class McpController {

    private static final Logger logger = LoggerFactory.getLogger(McpController.class);
    
    @Autowired
    private MowenApiService mowenApiService;
    
    // @Autowired(required = false)
    // private ChatModel chatModel; // 可选的AI功能

    /**
     * 获取可用工具列表
     * 
     * @return 工具列表
     */
    @GetMapping("/tools")
    public ResponseEntity<Map<String, Object>> getTools() {
        Map<String, Object> response = new HashMap<>();
        
        List<Map<String, Object>> tools = Arrays.asList(
            createToolDefinition(
                "create_note",
                "创建一篇新的墨问笔记，使用统一的富文本格式",
                createNoteSchema()
            ),
            createToolDefinition(
                "edit_note",
                "编辑现有的墨问笔记，完全替换笔记内容",
                editNoteSchema()
            ),
            createToolDefinition(
                "set_note_privacy",
                "设置笔记的隐私权限（公开、私有或规则公开）",
                setNotePrivacySchema()
            ),
            createToolDefinition(
                "upload_local_file",
                "上传本地文件到墨问笔记（支持图片、音频、PDF）",
                uploadLocalFileSchema()
            ),
            createToolDefinition(
                "upload_url_file",
                "通过URL上传文件到墨问笔记（支持图片、音频、PDF）",
                uploadUrlFileSchema()
            ),
            createToolDefinition(
                "reset_api_key",
                "重置墨问API密钥",
                resetApiKeySchema()
            )
        );
        
        response.put("tools", tools);
        return ResponseEntity.ok(response);
    }

    /**
     * 创建笔记工具
     * 
     * @param request 创建笔记请求
     * @return 创建结果
     */
    @PostMapping("/tools/create_note")
    public Mono<ResponseEntity<Map<String, Object>>> createNote(@RequestBody NoteModels.CreateNoteRequest request) {
        logger.info("🔧 MCP工具调用: create_note");
        
        return mowenApiService.createNote(request)
                .map(apiResponse -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("message", "笔记创建成功");
                    result.put("data", apiResponse.getData());
                    
                    logger.info("✅ 笔记创建成功");
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(throwable -> {
                    logger.error("❌ 笔记创建失败: {}", throwable.getMessage());
                    
                    Map<String, Object> error = new HashMap<>();
                    error.put("success", false);
                    error.put("message", "笔记创建失败: " + throwable.getMessage());
                    
                    return Mono.just(ResponseEntity.badRequest().body(error));
                });
    }

    /**
     * 编辑笔记工具
     * 
     * @param request 编辑笔记请求
     * @return 编辑结果
     */
    @PostMapping("/tools/edit_note")
    public Mono<ResponseEntity<Map<String, Object>>> editNote(@Valid @RequestBody NoteModels.EditNoteRequest request) {
        logger.info("🔧 MCP工具调用: edit_note - {}", request.getNoteId());
        
        return mowenApiService.editNote(request)
                .map(apiResponse -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("message", "笔记编辑成功");
                    result.put("data", apiResponse.getData());
                    
                    logger.info("✅ 笔记编辑成功: {}", request.getNoteId());
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(throwable -> {
                    logger.error("❌ 笔记编辑失败: {}", throwable.getMessage());
                    
                    Map<String, Object> error = new HashMap<>();
                    error.put("success", false);
                    error.put("message", "笔记编辑失败: " + throwable.getMessage());
                    
                    return Mono.just(ResponseEntity.badRequest().body(error));
                });
    }

    /**
     * 设置笔记隐私工具
     * 
     * @param request 设置笔记隐私请求
     * @return 设置结果
     */
    @PostMapping("/tools/set_note_privacy")
    public Mono<ResponseEntity<Map<String, Object>>> setNotePrivacy(@Valid @RequestBody NoteModels.SetNotePrivacyRequest request) {
        logger.info("🔧 MCP工具调用: set_note_privacy - {} ({})", request.getNoteId(), request.getPrivacyType());
        
        return mowenApiService.setNotePrivacy(request)
                .map(apiResponse -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("message", "笔记隐私设置成功");
                    result.put("data", apiResponse.getData());
                    
                    logger.info("✅ 笔记隐私设置成功: {}", request.getNoteId());
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(throwable -> {
                    logger.error("❌ 笔记隐私设置失败: {}", throwable.getMessage());
                    
                    Map<String, Object> error = new HashMap<>();
                    error.put("success", false);
                    error.put("message", "笔记隐私设置失败: " + throwable.getMessage());
                    
                    return Mono.just(ResponseEntity.badRequest().body(error));
                });
    }

    /**
     * 重置API密钥工具
     * 
     * @return 重置结果
     */
    @PostMapping("/tools/reset_api_key")
    public Mono<ResponseEntity<Map<String, Object>>> resetApiKey() {
        logger.info("🔧 MCP工具调用: reset_api_key");
        
        return mowenApiService.resetApiKey()
                .map(apiResponse -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("message", "API密钥重置成功");
                    result.put("data", apiResponse.getData());
                    
                    logger.info("✅ API密钥重置成功");
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(throwable -> {
                    logger.error("❌ API密钥重置失败: {}", throwable.getMessage());
                    
                    Map<String, Object> error = new HashMap<>();
                    error.put("success", false);
                    error.put("message", "API密钥重置失败: " + throwable.getMessage());
                    
                    return Mono.just(ResponseEntity.badRequest().body(error));
                });
    }

    /**
     * 上传本地文件工具
     * 
     * @param request 上传请求
     * @return 上传结果
     */
    @PostMapping("/tools/upload_local_file")
    public Mono<ResponseEntity<Map<String, Object>>> uploadLocalFile(@RequestBody Map<String, Object> request) {
        String filePath = (String) request.get("file_path");
        String fileType = (String) request.get("file_type");
        String fileName = (String) request.get("file_name");
        
        logger.info("🔧 MCP工具调用: upload_local_file - {}", filePath);
        
        int fileTypeInt = getFileTypeInt(fileType);
        if (fileTypeInt == -1) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "不支持的文件类型: " + fileType);
            return Mono.just(ResponseEntity.badRequest().body(error));
        }
        
        return mowenApiService.getUploadAuth(fileTypeInt, fileName != null ? fileName : extractFileName(filePath))
                .flatMap(authInfo -> mowenApiService.uploadLocalFile(authInfo, filePath))
                .map(uploadResult -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("message", "文件上传成功");
                    result.put("data", uploadResult);
                    
                    logger.info("✅ 文件上传成功: {}", filePath);
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(throwable -> {
                    logger.error("❌ 文件上传失败: {}", throwable.getMessage());
                    
                    Map<String, Object> error = new HashMap<>();
                    error.put("success", false);
                    error.put("message", "文件上传失败: " + throwable.getMessage());
                    
                    return Mono.just(ResponseEntity.badRequest().body(error));
                });
    }

    /**
     * 通过URL上传文件工具
     * 
     * @param request 上传请求
     * @return 上传结果
     */
    @PostMapping("/tools/upload_url_file")
    public Mono<ResponseEntity<Map<String, Object>>> uploadUrlFile(@RequestBody Map<String, Object> request) {
        String url = (String) request.get("url");
        String fileType = (String) request.get("file_type");
        String fileName = (String) request.get("file_name");
        
        logger.info("🔧 MCP工具调用: upload_url_file - {}", url);
        
        int fileTypeInt = getFileTypeInt(fileType);
        if (fileTypeInt == -1) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "不支持的文件类型: " + fileType);
            return Mono.just(ResponseEntity.badRequest().body(error));
        }
        
        return mowenApiService.uploadUrlFile(fileTypeInt, url, fileName)
                .map(uploadResult -> {
                    Map<String, Object> result = new HashMap<>();
                    result.put("success", true);
                    result.put("message", "文件上传成功");
                    result.put("data", uploadResult);
                    
                    logger.info("✅ 文件上传成功: {}", url);
                    return ResponseEntity.ok(result);
                })
                .onErrorResume(throwable -> {
                    logger.error("❌ 文件上传失败: {}", throwable.getMessage());
                    
                    Map<String, Object> error = new HashMap<>();
                    error.put("success", false);
                    error.put("message", "文件上传失败: " + throwable.getMessage());
                    
                    return Mono.just(ResponseEntity.badRequest().body(error));
                });
    }

    /**
     * Spring AI集成端点 - 处理AI模型的工具调用
     * 当前已注释，如需使用请添加Spring AI依赖并取消注释
     * 
     * @param prompt 提示信息
     * @return AI响应
     */
    /*
    @PostMapping("/ai/chat")
    public Mono<ResponseEntity<Map<String, Object>>> aiChat(@RequestBody Map<String, Object> prompt) {
        if (chatModel == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "AI模型未配置");
            return Mono.just(ResponseEntity.badRequest().body(error));
        }
        
        String message = (String) prompt.get("message");
        logger.info("🤖 AI聊天请求: {}", message);
        
        try {
            ChatResponse response = chatModel.call(new Prompt(message));
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "AI响应成功");
            result.put("response", response.getResult().getOutput().getContent());
            
            return Mono.just(ResponseEntity.ok(result));
        } catch (Exception e) {
            logger.error("❌ AI聊天失败: {}", e.getMessage());
            
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "AI聊天失败: " + e.getMessage());
            
            return Mono.just(ResponseEntity.badRequest().body(error));
        }
    }
    */

    // 工具定义辅助方法
    
    private Map<String, Object> createToolDefinition(String name, String description, Map<String, Object> inputSchema) {
        Map<String, Object> tool = new HashMap<>();
        tool.put("name", name);
        tool.put("description", description);
        tool.put("inputSchema", inputSchema);
        return tool;
    }

    private Map<String, Object> createNoteSchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        
        Map<String, Object> properties = new HashMap<>();
        
        // paragraphs 属性
        Map<String, Object> paragraphs = new HashMap<>();
        paragraphs.put("type", "array");
        paragraphs.put("description", "富文本段落列表，每个段落包含文本节点或特殊类型（引用、内链、文件）");
        properties.put("paragraphs", paragraphs);
        
        // auto_publish 属性
        Map<String, Object> autoPublish = new HashMap<>();
        autoPublish.put("type", "boolean");
        autoPublish.put("description", "是否自动发布，默认为false");
        properties.put("auto_publish", autoPublish);
        
        // tags 属性
        Map<String, Object> tags = new HashMap<>();
        tags.put("type", "array");
        tags.put("description", "笔记标签列表");
        properties.put("tags", tags);
        
        schema.put("properties", properties);
        schema.put("required", Arrays.asList("paragraphs"));
        
        return schema;
    }

    private Map<String, Object> editNoteSchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        
        Map<String, Object> properties = new HashMap<>();
        
        // note_id 属性
        Map<String, Object> noteId = new HashMap<>();
        noteId.put("type", "string");
        noteId.put("description", "要编辑的笔记ID");
        properties.put("note_id", noteId);
        
        // paragraphs 属性
        Map<String, Object> paragraphs = new HashMap<>();
        paragraphs.put("type", "array");
        paragraphs.put("description", "新的富文本段落列表，将完全替换原有内容");
        properties.put("paragraphs", paragraphs);
        
        schema.put("properties", properties);
        schema.put("required", Arrays.asList("note_id", "paragraphs"));
        
        return schema;
    }

    private Map<String, Object> setNotePrivacySchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        
        Map<String, Object> properties = new HashMap<>();
        
        // note_id 属性
        Map<String, Object> noteId = new HashMap<>();
        noteId.put("type", "string");
        noteId.put("description", "要设置隐私的笔记ID");
        properties.put("note_id", noteId);
        
        // privacy_type 属性
        Map<String, Object> privacyType = new HashMap<>();
        privacyType.put("type", "string");
        privacyType.put("enum", Arrays.asList("public", "private", "rule"));
        privacyType.put("description", "隐私类型：public(公开)、private(私有)、rule(规则公开)");
        properties.put("privacy_type", privacyType);
        
        // rule 属性
        Map<String, Object> rule = new HashMap<>();
        rule.put("type", "object");
        rule.put("description", "隐私规则（当privacy_type为rule时使用）");
        properties.put("rule", rule);
        
        schema.put("properties", properties);
        schema.put("required", Arrays.asList("note_id", "privacy_type"));
        
        return schema;
    }

    private Map<String, Object> resetApiKeySchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        schema.put("properties", new HashMap<>());
        return schema;
    }

    private Map<String, Object> uploadLocalFileSchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        
        Map<String, Object> properties = new HashMap<>();
        
        // file_path 属性
        Map<String, Object> filePath = new HashMap<>();
        filePath.put("type", "string");
        filePath.put("description", "本地文件的绝对路径");
        properties.put("file_path", filePath);
        
        // file_type 属性
        Map<String, Object> fileType = new HashMap<>();
        fileType.put("type", "string");
        fileType.put("enum", Arrays.asList("image", "audio", "pdf"));
        fileType.put("description", "文件类型：image(图片)、audio(音频)、pdf(PDF文档)");
        properties.put("file_type", fileType);
        
        // file_name 属性
        Map<String, Object> fileName = new HashMap<>();
        fileName.put("type", "string");
        fileName.put("description", "文件名（可选，如不提供则从路径中提取）");
        properties.put("file_name", fileName);
        
        schema.put("properties", properties);
        schema.put("required", Arrays.asList("file_path", "file_type"));
        
        return schema;
    }

    private Map<String, Object> uploadUrlFileSchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        
        Map<String, Object> properties = new HashMap<>();
        
        // url 属性
        Map<String, Object> url = new HashMap<>();
        url.put("type", "string");
        url.put("description", "文件的URL地址");
        properties.put("url", url);
        
        // file_type 属性
        Map<String, Object> fileType = new HashMap<>();
        fileType.put("type", "string");
        fileType.put("enum", Arrays.asList("image", "audio", "pdf"));
        fileType.put("description", "文件类型：image(图片)、audio(音频)、pdf(PDF文档)");
        properties.put("file_type", fileType);
        
        // file_name 属性
        Map<String, Object> fileName = new HashMap<>();
        fileName.put("type", "string");
        fileName.put("description", "文件名（可选）");
        properties.put("file_name", fileName);
        
        schema.put("properties", properties);
        schema.put("required", Arrays.asList("url", "file_type"));
        
        return schema;
    }

    // 辅助方法
    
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
        if (filePath == null) {
            return "unknown";
        }
        int lastSlash = Math.max(filePath.lastIndexOf('/'), filePath.lastIndexOf('\\'));
        return lastSlash >= 0 ? filePath.substring(lastSlash + 1) : filePath;
    }
}