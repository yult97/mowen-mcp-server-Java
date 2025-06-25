package cn.mowen.mcp.service;

import cn.mowen.mcp.config.MowenConfig;
import cn.mowen.mcp.exception.MowenApiException;
import cn.mowen.mcp.model.NoteModels;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.File;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 墨问API服务类
 * 
 * 封装所有与墨问API的交互功能，包括：
 * 1. 笔记创建和编辑
 * 2. 文件上传（本地文件和远程URL）
 * 3. 笔记权限设置
 * 4. API密钥管理
 * 
 * @author 江湖中人
 * @version 1.0.0
 */
@Service
public class MowenApiService {

    private static final Logger logger = LoggerFactory.getLogger(MowenApiService.class);
    
    private final WebClient webClient;
    private final MowenConfig config;
    private final ObjectMapper objectMapper;

    /**
     * 构造函数
     * 
     * @param config 墨问配置
     * @param objectMapper JSON对象映射器
     */
    public MowenApiService(MowenConfig config, ObjectMapper objectMapper) {
        this.config = config;
        this.objectMapper = objectMapper;
        this.webClient = WebClient.builder()
                .baseUrl(config.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + config.getApiKey())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * 创建笔记
     * 
     * @param request 创建笔记请求
     * @return API响应
     */
    public Mono<NoteModels.ApiResponse<Map<String, Object>>> createNote(NoteModels.CreateNoteRequest request) {
        logger.info("🚀 开始创建笔记，原始段落数: {}", request.getParagraphs().size());
        
        // 先处理包含文件的段落
        return processParagraphsWithFiles(request.getParagraphs())
                .flatMap(processedParagraphs -> {
                    logger.info("📋 文件处理完成，处理后段落数: {}", processedParagraphs.size());
                    
                    Map<String, Object> body = convertParagraphsToNoteAtom(processedParagraphs);
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("body", body);
                    
                    if (request.getAutoPublish() != null || request.getTags() != null) {
                        Map<String, Object> settings = new HashMap<>();
                        if (request.getAutoPublish() != null) {
                            settings.put("autoPublish", request.getAutoPublish());
                        }
                        if (request.getTags() != null) {
                            settings.put("tags", request.getTags());
                        }
                        payload.put("settings", settings);
                    }

                    if (config.isEnableDetailedLogging()) {
                        logger.info("📤 墨问API创建笔记请求");
                        logger.info("URL: {}/api/open/api/v1/note/create", config.getBaseUrl());
                        try {
                            logger.info("Payload: {}", objectMapper.writeValueAsString(payload));
                        } catch (JsonProcessingException e) {
                            logger.warn("无法序列化请求载荷: {}", e.getMessage());
                        }
                    }

                    return webClient.post()
                            .uri("/api/open/api/v1/note/create")
                            .body(BodyInserters.fromValue(payload))
                            .retrieve()
                            .bodyToMono(String.class)
                            .timeout(Duration.ofSeconds(config.getTimeout()))
                            .map(response -> handleResponse(response, "创建笔记"))
                            .onErrorMap(this::handleError);
                });
    }

    /**
     * 编辑笔记
     * 
     * @param request 编辑笔记请求
     * @return API响应
     */
    public Mono<NoteModels.ApiResponse<Map<String, Object>>> editNote(NoteModels.EditNoteRequest request) {
        logger.info("🚀 开始编辑笔记，笔记ID: {}, 原始段落数: {}", request.getNoteId(), request.getParagraphs().size());
        
        // 先处理包含文件的段落
        return processParagraphsWithFiles(request.getParagraphs())
                .flatMap(processedParagraphs -> {
                    logger.info("📋 文件处理完成，处理后段落数: {}", processedParagraphs.size());
                    
                    Map<String, Object> body = convertParagraphsToNoteAtom(processedParagraphs);
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("noteId", request.getNoteId());
                    payload.put("body", body);
                    
                    if (config.isEnableDetailedLogging()) {
                        logger.info("📤 墨问API编辑笔记请求: {}", request.getNoteId());
                        try {
                            logger.info("Payload: {}", objectMapper.writeValueAsString(payload));
                        } catch (JsonProcessingException e) {
                            logger.warn("无法序列化请求载荷: {}", e.getMessage());
                        }
                    }
                    
                    return webClient.post()
                            .uri("/api/open/api/v1/note/edit")
                            .body(BodyInserters.fromValue(payload))
                            .retrieve()
                            .bodyToMono(String.class)
                            .timeout(Duration.ofSeconds(config.getTimeout()))
                            .map(response -> handleResponse(response, "编辑笔记"))
                            .onErrorMap(this::handleError);
                });
    }

    /**
     * 设置笔记隐私
     * 
     * @param request 设置笔记隐私请求
     * @return API响应
     */
    public Mono<NoteModels.ApiResponse<Map<String, Object>>> setNotePrivacy(NoteModels.SetNotePrivacyRequest request) {
        Map<String, Object> privacySettings = new HashMap<>();
        privacySettings.put("type", request.getPrivacyType());
        if (request.getRule() != null) {
            privacySettings.put("rule", request.getRule());
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("noteId", request.getNoteId());
        payload.put("section", 1); // 1表示笔记隐私设置
        
        Map<String, Object> settings = new HashMap<>();
        settings.put("privacy", privacySettings);
        payload.put("settings", settings);

        if (config.isEnableDetailedLogging()) {
            logger.info("📤 墨问API设置笔记隐私请求: {}", request.getNoteId());
        }

        return webClient.post()
                .uri("/api/open/api/v1/note/set")
                .body(BodyInserters.fromValue(payload))
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(config.getTimeout()))
                .map(response -> handleResponse(response, "设置笔记隐私"))
                .onErrorMap(this::handleError);
    }

    /**
     * 重置API密钥
     * 
     * @return API响应
     */
    public Mono<NoteModels.ApiResponse<Map<String, Object>>> resetApiKey() {
        if (config.isEnableDetailedLogging()) {
            logger.info("📤 墨问API重置密钥请求");
        }

        return webClient.post()
                .uri("/api/open/api/v1/auth/key/reset")
                .body(BodyInserters.fromValue(new HashMap<>()))
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(config.getTimeout()))
                .map(response -> handleResponse(response, "重置API密钥"))
                .onErrorMap(this::handleError);
    }

    /**
     * 获取上传授权信息
     * 
     * @param fileType 文件类型 (1=图片, 2=音频, 3=PDF)
     * @param fileName 文件名
     * @return 上传授权信息
     */
    public Mono<NoteModels.UploadAuthInfo> getUploadAuth(int fileType, String fileName) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("fileType", fileType);
        payload.put("fileName", fileName);

        if (config.isEnableDetailedLogging()) {
            logger.info("📤 墨问API获取上传授权请求: {}", fileName);
        }

        return webClient.post()
                .uri("/api/open/api/v1/upload/prepare")
                .body(BodyInserters.fromValue(payload))
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(config.getTimeout()))
                .map(response -> {
                    NoteModels.ApiResponse<Map<String, Object>> apiResponse = handleResponse(response, "获取上传授权");
                    Map<String, Object> data = apiResponse.getData();
                    
                    NoteModels.UploadAuthInfo authInfo = new NoteModels.UploadAuthInfo();
                    authInfo.setForm((Map<String, Object>) data.get("form"));
                    authInfo.setEndpoint((String) data.get("endpoint"));
                    authInfo.setFileId((String) data.get("fileId"));
                    
                    return authInfo;
                })
                .onErrorMap(this::handleError);
    }

    /**
     * 本地文件上传
     * 
     * @param authInfo 上传授权信息
     * @param filePath 本地文件路径
     * @return 上传结果
     */
    public Mono<Map<String, Object>> uploadLocalFile(NoteModels.UploadAuthInfo authInfo, String filePath) {
        File file = new File(filePath);
        if (!file.exists()) {
            return Mono.error(new MowenApiException(400, "文件不存在: " + filePath));
        }

        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        
        // 添加表单数据
        Map<String, Object> formData = authInfo.getForm();
        for (Map.Entry<String, Object> entry : formData.entrySet()) {
            if (!"file".equals(entry.getKey())) {
                builder.part(entry.getKey(), entry.getValue());
            }
        }
        
        // 添加文件
        builder.part("file", new FileSystemResource(file));

        if (config.isEnableDetailedLogging()) {
            logger.info("📤 文件上传到端点: {}", authInfo.getEndpoint());
        }

        return WebClient.create()
                .post()
                .uri(authInfo.getEndpoint())
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(config.getUploadTimeout()))
                .map(response -> {
                    try {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> result = objectMapper.readValue(response, Map.class);
                        return result;
                    } catch (JsonProcessingException e) {
                        throw new MowenApiException("文件上传响应解析失败", e);
                    }
                })
                .onErrorMap(this::handleError);
    }

    /**
     * 远程URL文件上传
     * 
     * @param fileType 文件类型 (1=图片, 2=音频, 3=PDF)
     * @param url 文件URL
     * @param fileName 文件名（可选）
     * @return 上传结果
     */
    public Mono<Map<String, Object>> uploadUrlFile(int fileType, String url, String fileName) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("fileType", fileType);
        payload.put("url", url);
        if (fileName != null) {
            payload.put("fileName", fileName);
        }

        if (config.isEnableDetailedLogging()) {
            logger.info("📤 墨问API远程URL文件上传请求: {}", url);
        }

        return webClient.post()
                .uri("/api/open/api/v1/upload/url")
                .body(BodyInserters.fromValue(payload))
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(config.getUploadTimeout()))
                .map(response -> {
                    NoteModels.ApiResponse<Map<String, Object>> apiResponse = handleResponse(response, "远程URL文件上传");
                    return apiResponse.getData();
                })
                .onErrorMap(this::handleError);
    }

    /**
     * 处理包含文件的段落列表，将文件段落转换为实际的文件节点
     * 
     * @param paragraphs 段落列表
     * @return 处理后的段落列表
     */
    private Mono<List<NoteModels.Paragraph>> processParagraphsWithFiles(List<NoteModels.Paragraph> paragraphs) {
        List<Mono<NoteModels.Paragraph>> processedParagraphs = new ArrayList<>();
        
        for (int i = 0; i < paragraphs.size(); i++) {
            NoteModels.Paragraph paragraph = paragraphs.get(i);
            final int index = i;
            
            if (paragraph instanceof NoteModels.FileParagraph) {
                // 文件段落需要上传处理
                NoteModels.FileParagraph fileParagraph = (NoteModels.FileParagraph) paragraph;
                logger.info("📁 处理文件段落 {}: {}", index, fileParagraph.getSourcePath());
                
                Mono<NoteModels.Paragraph> processedFile = processFileUpload(fileParagraph)
                    .map(fileNode -> {
                        logger.info("✅ 文件段落 {} 处理完成", index);
                        return fileNode;
                    })
                    .onErrorResume(error -> {
                        logger.error("❌ 文件段落 {} 上传失败: {}", index, error.getMessage());
                        // 创建错误提示段落
                        NoteModels.TextParagraph errorParagraph = new NoteModels.TextParagraph();
                        NoteModels.TextNode errorText = new NoteModels.TextNode();
                        errorText.setText("⚠️ 文件上传失败：" + error.getMessage());
                        errorText.setHighlight(true);
                        errorParagraph.setTexts(List.of(errorText));
                        return Mono.just(errorParagraph);
                    });
                processedParagraphs.add(processedFile);
            } else {
                // 普通段落直接添加
                logger.info("📄 处理普通段落 {}: {}", index, paragraph.getType());
                processedParagraphs.add(Mono.just(paragraph));
            }
        }
        
        return Flux.fromIterable(processedParagraphs)
                .flatMap(mono -> mono)
                .collectList();
    }
    
    /**
     * 处理单个文件上传
     * 
     * @param fileParagraph 文件段落
     * @return 文件节点段落
     */
    private Mono<NoteModels.Paragraph> processFileUpload(NoteModels.FileParagraph fileParagraph) {
        String fileType = fileParagraph.getFileType();
        String sourceType = fileParagraph.getSourceType();
        String sourcePath = fileParagraph.getSourcePath();
        
        // 获取文件类型代码
        int fileTypeCode = getFileTypeCode(fileType);
        if (fileTypeCode == -1) {
            return Mono.error(new IllegalArgumentException("不支持的文件类型: " + fileType));
        }
        
        if ("local".equals(sourceType)) {
            // 本地文件上传
            String fileName = Paths.get(sourcePath).getFileName().toString();
            return getUploadAuth(fileTypeCode, fileName)
                    .flatMap(authInfo -> uploadLocalFile(authInfo, sourcePath))
                    .map(uploadResult -> {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> fileInfo = (Map<String, Object>) uploadResult.get("file");
                        String fileId = (String) fileInfo.get("fileId");
                        return createFileNodeParagraph(fileType, fileId, fileParagraph.getMetadata());
                    });
        } else if ("url".equals(sourceType)) {
            // URL文件上传
            String fileName = Paths.get(sourcePath).getFileName().toString();
            return uploadUrlFile(fileTypeCode, sourcePath, fileName)
                    .map(uploadResult -> {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> fileInfo = (Map<String, Object>) uploadResult.get("file");
                        String fileId = (String) fileInfo.get("fileId");
                        return createFileNodeParagraph(fileType, fileId, fileParagraph.getMetadata());
                    });
        } else {
            return Mono.error(new IllegalArgumentException("不支持的源类型: " + sourceType));
        }
    }
    
    /**
     * 获取文件类型代码
     */
    private int getFileTypeCode(String fileType) {
        switch (fileType.toLowerCase()) {
            case "image": return 1;
            case "audio": return 2;
            case "pdf": return 3;
            default: return -1;
        }
    }
    
    /**
     * 创建文件节点段落
     */
    private NoteModels.Paragraph createFileNodeParagraph(String fileType, String fileId, Map<String, Object> metadata) {
        // 这里需要创建一个特殊的段落类型来表示文件节点
        // 由于现有的段落类型不支持直接的文件节点，我们创建一个包含文件信息的文本段落
        NoteModels.TextParagraph fileParagraph = new NoteModels.TextParagraph();
        NoteModels.TextNode fileText = new NoteModels.TextNode();
        
        // 根据文件类型设置不同的显示文本
        String displayText;
        switch (fileType.toLowerCase()) {
            case "image":
                displayText = "🖼️ 图片文件 (ID: " + fileId + ")";
                break;
            case "audio":
                displayText = "🎵 音频文件 (ID: " + fileId + ")";
                break;
            case "pdf":
                displayText = "📄 PDF文件 (ID: " + fileId + ")";
                break;
            default:
                displayText = "📁 文件 (ID: " + fileId + ")";
        }
        
        fileText.setText(displayText);
        fileParagraph.setTexts(List.of(fileText));
        
        // 在实际的实现中，这里应该返回一个特殊的文件节点类型
        // 但由于当前的架构限制，我们暂时使用文本段落来表示
        return fileParagraph;
    }
    
    /**
     * 将段落列表转换为墨问API所需的NoteAtom格式
     * 修复版本：正确处理引用段落、内链笔记和文件段落的格式
     * 
     * @param paragraphs 段落列表
     * @return NoteAtom格式的Map
     */
    private Map<String, Object> convertParagraphsToNoteAtom(List<NoteModels.Paragraph> paragraphs) {
        Map<String, Object> noteAtom = new HashMap<>();
        noteAtom.put("type", "doc");
        
        List<Map<String, Object>> content = new ArrayList<>();
        
        for (NoteModels.Paragraph paragraph : paragraphs) {
            if (paragraph instanceof NoteModels.TextParagraph) {
                // 普通文本段落
                NoteModels.TextParagraph textParagraph = (NoteModels.TextParagraph) paragraph;
                Map<String, Object> paragraphMap = createTextParagraph(textParagraph.getTexts(), "paragraph");
                content.add(paragraphMap);
                
            } else if (paragraph instanceof NoteModels.QuoteParagraph) {
                // 引用段落 - 修复：使用正确的"quote"类型而不是"blockquote"
                NoteModels.QuoteParagraph quoteParagraph = (NoteModels.QuoteParagraph) paragraph;
                Map<String, Object> quoteMap = createTextParagraph(quoteParagraph.getTexts(), "quote");
                content.add(quoteMap);
                
            } else if (paragraph instanceof NoteModels.NoteParagraph) {
                // 内链笔记段落 - 修复：使用正确的"note"类型和"attrs"结构
                NoteModels.NoteParagraph noteParagraph = (NoteModels.NoteParagraph) paragraph;
                Map<String, Object> noteMap = new HashMap<>();
                noteMap.put("type", "note");
                Map<String, Object> attrs = new HashMap<>();
                attrs.put("uuid", noteParagraph.getNoteId());
                noteMap.put("attrs", attrs);
                content.add(noteMap);
                
            } else if (paragraph instanceof NoteModels.FileParagraph) {
                // 文件段落 - 修复：根据文件类型创建正确的节点结构
                NoteModels.FileParagraph fileParagraph = (NoteModels.FileParagraph) paragraph;
                Map<String, Object> fileMap = createFileNode(fileParagraph);
                if (fileMap != null) {
                    content.add(fileMap);
                }
            }
        }
        
        noteAtom.put("content", content);
        return noteAtom;
    }
    
    /**
     * 创建文本段落（普通段落或引用段落）
     * 
     * @param texts 文本节点列表
     * @param type 段落类型（"paragraph" 或 "quote"）
     * @return 段落Map
     */
    private Map<String, Object> createTextParagraph(List<NoteModels.TextNode> texts, String type) {
        Map<String, Object> paragraphMap = new HashMap<>();
        paragraphMap.put("type", type);
        
        List<Map<String, Object>> content = new ArrayList<>();
        
        if (texts != null && !texts.isEmpty()) {
            for (NoteModels.TextNode textNode : texts) {
                Map<String, Object> textMap = new HashMap<>();
                textMap.put("type", "text");
                textMap.put("text", textNode.getText());
                
                // 处理文本标记（加粗、高亮、链接）
                List<Map<String, Object>> marks = new ArrayList<>();
                
                if (textNode.getBold() != null && textNode.getBold()) {
                    marks.add(Map.of("type", "bold"));
                }
                
                if (textNode.getHighlight() != null && textNode.getHighlight()) {
                    marks.add(Map.of("type", "highlight"));
                }
                
                if (textNode.getLink() != null && !textNode.getLink().trim().isEmpty()) {
                    marks.add(Map.of("type", "link", "attrs", Map.of("href", textNode.getLink())));
                }
                
                if (!marks.isEmpty()) {
                    textMap.put("marks", marks);
                }
                
                content.add(textMap);
            }
        }
        
        paragraphMap.put("content", content);
        return paragraphMap;
    }
    
    /**
     * 创建文件节点
     * 
     * @param fileParagraph 文件段落
     * @return 文件节点Map，如果文件类型不支持则返回null
     */
    private Map<String, Object> createFileNode(NoteModels.FileParagraph fileParagraph) {
        String fileType = fileParagraph.getFileType();
        if (fileType == null) {
            logger.warn("文件段落缺少文件类型信息");
            return null;
        }
        
        Map<String, Object> fileMap = new HashMap<>();
        Map<String, Object> attrs = new HashMap<>();
        
        switch (fileType.toLowerCase()) {
            case "image":
                fileMap.put("type", "image");
                // 这里应该是上传后的文件ID，而不是本地路径
                // 实际使用时需要先上传文件获取ID
                attrs.put("uuid", "file-id-placeholder");
                if (fileParagraph.getMetadata() != null) {
                    Object alt = fileParagraph.getMetadata().get("alt");
                    Object align = fileParagraph.getMetadata().get("align");
                    if (alt != null) attrs.put("alt", alt.toString());
                    if (align != null) attrs.put("align", align.toString());
                }
                break;
                
            case "audio":
                fileMap.put("type", "audio");
                attrs.put("audio-uuid", "file-id-placeholder");
                if (fileParagraph.getMetadata() != null) {
                    Object showNote = fileParagraph.getMetadata().get("show_note");
                    if (showNote != null) attrs.put("show-note", showNote.toString());
                }
                break;
                
            case "pdf":
                fileMap.put("type", "pdf");
                attrs.put("uuid", "file-id-placeholder");
                break;
                
            default:
                logger.warn("不支持的文件类型: {}", fileType);
                return null;
        }
        
        fileMap.put("attrs", attrs);
        return fileMap;
    }

    /**
     * 处理HTTP响应
     * 
     * @param responseText 响应文本
     * @param operation 操作描述
     * @return API响应对象
     */
    private NoteModels.ApiResponse<Map<String, Object>> handleResponse(String responseText, String operation) {
        if (config.isEnableDetailedLogging()) {
            logger.info("📥 {} - 响应内容: {}", operation, responseText);
        }

        try {
            JsonNode jsonNode = objectMapper.readTree(responseText);
            
            NoteModels.ApiResponse<Map<String, Object>> response = new NoteModels.ApiResponse<>();
            
            // 检查是否为标准API响应格式（包含code字段）
            if (jsonNode.has("code")) {
                response.setCode(jsonNode.path("code").asInt(0));
                response.setReason(jsonNode.path("reason").asText(""));
                response.setMessage(jsonNode.path("message").asText(""));
                
                if (jsonNode.has("data")) {
                    response.setData(objectMapper.convertValue(jsonNode.get("data"), Map.class));
                }
                
                if (jsonNode.has("metadata")) {
                    response.setMetadata(objectMapper.convertValue(jsonNode.get("metadata"), Map.class));
                }
            } else {
                // 处理直接返回数据的情况（如创建笔记返回{"noteId":"xxx"}）
                response.setCode(200); // 假设成功
                response.setMessage("操作成功");
                response.setData(objectMapper.convertValue(jsonNode, Map.class));
            }
            
            return response;
        } catch (JsonProcessingException e) {
            logger.error("❌ {} - JSON解析失败: {}", operation, e.getMessage());
            logger.error("📄 原始响应内容: {}", responseText);
            throw new MowenApiException("响应JSON解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 处理错误
     * 
     * @param throwable 异常
     * @return 墨问API异常
     */
    private Throwable handleError(Throwable throwable) {
        if (throwable instanceof WebClientResponseException) {
            WebClientResponseException ex = (WebClientResponseException) throwable;
            String responseText = ex.getResponseBodyAsString();
            
            try {
                JsonNode errorJson = objectMapper.readTree(responseText);
                String reason = errorJson.path("reason").asText("UNKNOWN");
                String message = errorJson.path("message").asText("未知错误");
                
                logDetailedError(ex.getStatusCode().value(), reason, message, responseText);
                
                return new MowenApiException(ex.getStatusCode().value(), reason, message, responseText);
            } catch (JsonProcessingException e) {
                logger.error("❌ 错误响应JSON解析失败: {}", e.getMessage());
                return new MowenApiException(ex.getStatusCode().value(), ex.getMessage());
            }
        }
        
        return new MowenApiException("网络或其他错误: " + throwable.getMessage(), throwable);
    }

    /**
     * 记录详细错误信息
     * 
     * @param statusCode HTTP状态码
     * @param reason 错误原因
     * @param message 错误信息
     * @param responseText 响应文本
     */
    private void logDetailedError(int statusCode, String reason, String message, String responseText) {
        if (statusCode >= 400 && statusCode < 500) {
            logger.warn("⚠️ 客户端错误 [{}]", statusCode);
            logger.warn("🔍 错误原因: {}", reason);
            logger.warn("📝 错误信息: {}", message);
            
            switch (reason) {
                case "LOGIN":
                    logger.error("🔑 认证失败 - 请检查API密钥是否正确或已过期");
                    break;
                case "PARAMS":
                    logger.error("📋 参数错误 - 请检查请求参数格式和内容");
                    break;
                case "PERM":
                    logger.error("🚫 权限不足 - 无法访问该资源");
                    break;
                case "NOT_FOUND":
                    logger.error("🔍 资源未找到 - 请检查资源ID是否正确");
                    break;
                case "RATELIMIT":
                    logger.error("⏰ 请求频率限制 - 请稍后重试");
                    break;
                case "RISKY":
                    logger.error("⚠️ 风险请求 - 请求被安全策略拦截");
                    break;
                case "BLOCKED":
                    logger.error("🚫 账户被封禁 - 请联系客服");
                    break;
                case "Quota":
                    logger.error("📊 配额不足 - 已达到API调用限制");
                    break;
            }
        } else if (statusCode >= 500) {
            logger.error("❌ 服务器错误 [{}]", statusCode);
            logger.error("🔍 错误原因: {}", reason);
            logger.error("📝 错误信息: {}", message);
        }
        
        if (config.isEnableDetailedLogging()) {
            logger.debug("📄 完整响应: {}", responseText);
        }
    }
}