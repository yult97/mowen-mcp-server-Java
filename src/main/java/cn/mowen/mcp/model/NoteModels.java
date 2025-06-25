package cn.mowen.mcp.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeName;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 墨问笔记数据模型类
 * 
 * 定义了墨问笔记API中使用的各种数据结构，包括：
 * - 富文本段落结构
 * - 文件上传结构
 * - 笔记设置结构
 * - API响应结构
 * 
 * @author 江湖中人
 * @version 1.0.0
 */
public class NoteModels {

    /**
     * 文本节点 - 富文本的基本单元
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TextNode {
        @NotBlank(message = "文本内容不能为空")
        private String text;
        
        private Boolean bold;
        private Boolean highlight;
        private String link;

        public TextNode() {}

        public TextNode(String text) {
            this.text = text;
        }

        public TextNode(String text, Boolean bold, Boolean highlight, String link) {
            this.text = text;
            this.bold = bold;
            this.highlight = highlight;
            this.link = link;
        }

        // Getters and Setters
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public Boolean getBold() { return bold; }
        public void setBold(Boolean bold) { this.bold = bold; }
        public Boolean getHighlight() { return highlight; }
        public void setHighlight(Boolean highlight) { this.highlight = highlight; }
        public String getLink() { return link; }
        public void setLink(String link) { this.link = link; }
    }

    /**
     * 段落基类
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type", defaultImpl = TextParagraph.class)
    @JsonSubTypes({
        @JsonSubTypes.Type(value = TextParagraph.class, name = "text"),
        @JsonSubTypes.Type(value = QuoteParagraph.class, name = "quote"),
        @JsonSubTypes.Type(value = NoteParagraph.class, name = "note"),
        @JsonSubTypes.Type(value = FileParagraph.class, name = "file")
    })
    public static abstract class Paragraph {
        private String type;

        public Paragraph(String type) {
            this.type = type;
        }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
    }

    /**
     * 普通文本段落
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonTypeName("text")
    public static class TextParagraph extends Paragraph {
        @NotNull(message = "文本节点列表不能为空")
        private List<TextNode> texts;

        public TextParagraph() {
            super(null); // 普通段落不需要type字段
        }

        public TextParagraph(List<TextNode> texts) {
            super(null);
            this.texts = texts;
        }

        public List<TextNode> getTexts() { return texts; }
        public void setTexts(List<TextNode> texts) { this.texts = texts; }
        
        /**
         * 兼容性方法：支持content字段
         * 当接收到content字段时，将其转换为TextNode并设置到texts字段
         */
        @JsonSetter("content")
        public void setContent(String content) {
            if (content != null && !content.trim().isEmpty()) {
                this.texts = List.of(new TextNode(content));
            }
        }
        
        /**
         * 兼容性方法：支持content字段的getter
         */
        @JsonIgnore
        public String getContent() {
            if (texts != null && !texts.isEmpty()) {
                return texts.get(0).getText();
            }
            return null;
        }
    }

    /**
     * 引用段落
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonTypeName("quote")
    public static class QuoteParagraph extends Paragraph {
        @NotNull(message = "引用文本节点列表不能为空")
        private List<TextNode> texts;

        public QuoteParagraph() {
            super("quote");
        }

        public QuoteParagraph(List<TextNode> texts) {
            super("quote");
            this.texts = texts;
        }

        public List<TextNode> getTexts() { return texts; }
        public void setTexts(List<TextNode> texts) { this.texts = texts; }
    }

    /**
     * 内链笔记段落
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonTypeName("note")
    public static class NoteParagraph extends Paragraph {
        @NotBlank(message = "笔记ID不能为空")
        @JsonProperty("note_id")
        private String noteId;

        public NoteParagraph() {
            super("note");
        }

        public NoteParagraph(String noteId) {
            super("note");
            this.noteId = noteId;
        }

        public String getNoteId() { return noteId; }
        public void setNoteId(String noteId) { this.noteId = noteId; }
    }

    /**
     * 文件段落
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonTypeName("file")
    public static class FileParagraph extends Paragraph {
        @NotBlank(message = "文件类型不能为空")
        @JsonProperty("file_type")
        private String fileType; // image, audio, pdf
        
        @NotBlank(message = "源类型不能为空")
        @JsonProperty("source_type")
        private String sourceType; // local, url
        
        @NotBlank(message = "源路径不能为空")
        @JsonProperty("source_path")
        private String sourcePath;
        
        private Map<String, Object> metadata;

        public FileParagraph() {
            super("file");
        }

        public FileParagraph(String fileType, String sourceType, String sourcePath, Map<String, Object> metadata) {
            super("file");
            this.fileType = fileType;
            this.sourceType = sourceType;
            this.sourcePath = sourcePath;
            this.metadata = metadata;
        }

        // Getters and Setters
        public String getFileType() { return fileType; }
        public void setFileType(String fileType) { this.fileType = fileType; }
        public String getSourceType() { return sourceType; }
        public void setSourceType(String sourceType) { this.sourceType = sourceType; }
        public String getSourcePath() { return sourcePath; }
        public void setSourcePath(String sourcePath) { this.sourcePath = sourcePath; }
        public Map<String, Object> getMetadata() { return metadata; }
        public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    }

    /**
     * 笔记创建请求
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CreateNoteRequest {
        @NotNull(message = "段落列表不能为空")
        private List<Paragraph> paragraphs;
        
        @JsonProperty("auto_publish")
        private Boolean autoPublish = false;
        
        private List<String> tags;

        public CreateNoteRequest() {}

        public CreateNoteRequest(List<Paragraph> paragraphs, Boolean autoPublish, List<String> tags) {
            this.paragraphs = paragraphs;
            this.autoPublish = autoPublish;
            this.tags = tags;
        }

        // Getters and Setters
        public List<Paragraph> getParagraphs() { return paragraphs; }
        public void setParagraphs(List<Paragraph> paragraphs) { this.paragraphs = paragraphs; }
        public Boolean getAutoPublish() { return autoPublish; }
        public void setAutoPublish(Boolean autoPublish) { this.autoPublish = autoPublish; }
        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }
    }

    /**
     * 笔记编辑请求
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EditNoteRequest {
        @NotBlank(message = "笔记ID不能为空")
        @JsonProperty("note_id")
        private String noteId;
        
        @NotNull(message = "段落列表不能为空")
        private List<Paragraph> paragraphs;

        public EditNoteRequest() {}

        public EditNoteRequest(String noteId, List<Paragraph> paragraphs) {
            this.noteId = noteId;
            this.paragraphs = paragraphs;
        }

        // Getters and Setters
        public String getNoteId() { return noteId; }
        public void setNoteId(String noteId) { this.noteId = noteId; }
        public List<Paragraph> getParagraphs() { return paragraphs; }
        public void setParagraphs(List<Paragraph> paragraphs) { this.paragraphs = paragraphs; }
    }

    /**
     * 笔记隐私设置请求
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SetNotePrivacyRequest {
        @NotBlank(message = "笔记ID不能为空")
        @JsonProperty("note_id")
        private String noteId;
        
        @NotBlank(message = "隐私类型不能为空")
        @JsonProperty("privacy_type")
        private String privacyType; // public, private, rule
        
        private Map<String, Object> rule;

        public SetNotePrivacyRequest() {}

        public SetNotePrivacyRequest(String noteId, String privacyType, Map<String, Object> rule) {
            this.noteId = noteId;
            this.privacyType = privacyType;
            this.rule = rule;
        }

        // Getters and Setters
        public String getNoteId() { return noteId; }
        public void setNoteId(String noteId) { this.noteId = noteId; }
        public String getPrivacyType() { return privacyType; }
        public void setPrivacyType(String privacyType) { this.privacyType = privacyType; }
        public Map<String, Object> getRule() { return rule; }
        public void setRule(Map<String, Object> rule) { this.rule = rule; }
    }

    /**
     * API响应基类
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ApiResponse<T> {
        private int code;
        private String reason;
        private String message;
        private T data;
        private Map<String, Object> metadata;

        public ApiResponse() {}

        public ApiResponse(int code, String reason, String message, T data) {
            this.code = code;
            this.reason = reason;
            this.message = message;
            this.data = data;
        }

        // Getters and Setters
        public int getCode() { return code; }
        public void setCode(int code) { this.code = code; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public T getData() { return data; }
        public void setData(T data) { this.data = data; }
        public Map<String, Object> getMetadata() { return metadata; }
        public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    }

    /**
     * 文件上传授权信息
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UploadAuthInfo {
        private Map<String, Object> form;
        private String endpoint;
        private String fileId;

        public UploadAuthInfo() {}

        // Getters and Setters
        public Map<String, Object> getForm() { return form; }
        public void setForm(Map<String, Object> form) { this.form = form; }
        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public String getFileId() { return fileId; }
        public void setFileId(String fileId) { this.fileId = fileId; }
    }

    /**
     * 创建笔记响应
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CreateNoteResponse {
        @JsonProperty("note_id")
        private String noteId;
        private String url;

        public CreateNoteResponse() {}

        public CreateNoteResponse(String noteId, String url) {
            this.noteId = noteId;
            this.url = url;
        }

        // Getters and Setters
        public String getNoteId() { return noteId; }
        public void setNoteId(String noteId) { this.noteId = noteId; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    /**
     * 编辑笔记响应
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EditNoteResponse {
        @JsonProperty("note_id")
        private String noteId;
        private String url;

        public EditNoteResponse() {}

        public EditNoteResponse(String noteId, String url) {
            this.noteId = noteId;
            this.url = url;
        }

        // Getters and Setters
        public String getNoteId() { return noteId; }
        public void setNoteId(String noteId) { this.noteId = noteId; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    /**
     * 设置笔记隐私响应
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SetNotePrivacyResponse {
        @JsonProperty("note_id")
        private String noteId;
        @JsonProperty("privacy_type")
        private String privacyType;

        public SetNotePrivacyResponse() {}

        public SetNotePrivacyResponse(String noteId, String privacyType) {
            this.noteId = noteId;
            this.privacyType = privacyType;
        }

        // Getters and Setters
        public String getNoteId() { return noteId; }
        public void setNoteId(String noteId) { this.noteId = noteId; }
        public String getPrivacyType() { return privacyType; }
        public void setPrivacyType(String privacyType) { this.privacyType = privacyType; }
    }

    /**
     * 文件上传响应
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class UploadFileResponse {
        @JsonProperty("file_key")
        private String fileKey;
        @JsonProperty("file_url")
        private String fileUrl;
        @JsonProperty("file_name")
        private String fileName;
        @JsonProperty("file_type")
        private String fileType;

        public UploadFileResponse() {}

        public UploadFileResponse(String fileKey, String fileUrl, String fileName, String fileType) {
            this.fileKey = fileKey;
            this.fileUrl = fileUrl;
            this.fileName = fileName;
            this.fileType = fileType;
        }

        // Getters and Setters
        public String getFileKey() { return fileKey; }
        public void setFileKey(String fileKey) { this.fileKey = fileKey; }
        public String getFileUrl() { return fileUrl; }
        public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public String getFileType() { return fileType; }
        public void setFileType(String fileType) { this.fileType = fileType; }
    }

    /**
     * 重置API密钥响应
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ResetApiKeyResponse {
        @JsonProperty("api_key")
        private String apiKey;
        private String message;

        public ResetApiKeyResponse() {}

        public ResetApiKeyResponse(String apiKey, String message) {
            this.apiKey = apiKey;
            this.message = message;
        }

        // Getters and Setters
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }
}