package com.lzh.models.knowledge;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/** AI 知识库模块请求与响应模型；字段名同时作为 Java/Python JSON 契约。 */
public final class KnowledgeModels {
    private KnowledgeModels() {}

    /** 知识库分页查询条件。 */
    @Data
    public static class QueryReq {
        private String keyword;
        private String status;
        private Integer pageNum = 1;
        private Integer pageSize = 10;
        public int page() { return pageNum == null ? 1 : Math.max(1, pageNum); }
        public int size() { return pageSize == null ? 10 : Math.max(1, Math.min(100, pageSize)); }
        public int offset() { return (page() - 1) * size(); }
    }

    /** 新建或修改知识库。 */
    @Data
    public static class SaveReq {
        @NotBlank(message = "知识库名称不能为空")
        @Size(max = 100, message = "知识库名称不能超过100个字符")
        private String knowledgeBaseName;
        @Size(max = 500, message = "知识库说明不能超过500个字符")
        private String description;
        @Pattern(regexp = "ACTIVE|INACTIVE", message = "状态只能是ACTIVE或INACTIVE")
        private String status = "ACTIVE";
    }

    /** 管理端知识库列表项。 */
    @Data
    public static class KnowledgeBaseVo {
        private Long id;
        private String knowledgeBaseName;
        private String description;
        private String status;
        private Long documentCount;
        private Long indexedDocumentCount;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    /** 浏览器上传 TOS 成功后，提交给 Java 建档并触发索引。 */
    @Data
    public static class IndexDocumentReq {
        @NotBlank(message = "文档名称不能为空")
        @Size(max = 255, message = "文档名称不能超过255个字符")
        private String documentName;
        @NotBlank(message = "TOS对象Key不能为空")
        @Size(max = 500, message = "TOS对象Key不能超过500个字符")
        private String objectKey;
        @NotNull(message = "文件大小不能为空")
        @Positive(message = "文件不能为空")
        private Long fileSize;
    }

    /** MySQL 文档记录及索引状态。 */
    @Data
    public static class DocumentVo {
        private Long id;
        private Long knowledgeBaseId;
        private String documentName;
        private String objectKey;
        private Long fileSize;
        private Integer version;
        private String indexStatus;
        private Integer chunkCount;
        private Integer vectorDim;
        private String errorMessage;
        private LocalDateTime indexedAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    /** Java 调用 Python LlamaIndex 入库接口的请求。 */
    @Data
    public static class PythonIndexReq {
        private String knowledgeBaseId;
        private String documentId;
        private String documentName;
        private Integer version;
        private String downloadUrl;
    }

    /** Python 完成 Milvus 入库后返回的统计。 */
    @Data
    public static class PythonIndexRes {
        private String knowledgeBaseId;
        private String documentId;
        private Integer chunkCount;
        private Integer vectorDim;
    }

    /** 管理端查看的单个 LlamaIndex Node。 */
    @Data
    public static class ChunkVo {
        private String nodeId;
        private Integer chunkIndex;
        private String content;
        private String headerPath;
        private String documentName;
        private Integer version;
    }

    /** Node 分页结果。 */
    @Data
    public static class ChunkPageVo {
        private Integer pageNum;
        private Integer pageSize;
        private Long total;
        private List<ChunkVo> list;
    }

    /** 通知 Python 清理文档向量。 */
    @Data
    public static class PythonDeleteReq {
        private String knowledgeBaseId;
        private String documentId;
    }

    /** 管理端检索调试请求；documentId 为空时检索整个知识库。 */
    @Data
    public static class SearchReq {
        @NotNull(message = "知识库不能为空")
        @Positive(message = "知识库ID不合法")
        private Long knowledgeBaseId;
        @Positive(message = "文档ID不合法")
        private Long documentId;
        @NotBlank(message = "检索问题不能为空")
        @Size(max = 2000, message = "检索问题不能超过2000个字符")
        private String question;
        @NotNull(message = "召回数量不能为空")
        @Min(value = 1, message = "召回数量不能小于1")
        @Max(value = 20, message = "召回数量不能大于20")
        private Integer limit = 8;
    }

    /** Java 传给 Python 的检索契约，ID 使用字符串以匹配 Milvus metadata。 */
    @Data
    public static class PythonSearchReq {
        private String knowledgeBaseId;
        private String documentId;
        private String question;
        private Integer limit;
    }

    /** 单个精排命中；score 是最终排序分数。 */
    @Data
    public static class SearchHitVo {
        private Long documentId;
        private String documentName;
        private String nodeId;
        private Integer chunkIndex;
        private String content;
        private String headerPath;
        private Double score;
        private Double vectorScore;
        private Double rerankScore;
    }

    /** Python 返回的原始字符串 ID 响应。 */
    @Data
    public static class PythonSearchRes {
        private String knowledgeBaseId;
        private String answer;
        private String prompt;
        private Boolean rerankDegraded;
        private List<PythonSearchHit> hits;
    }

    @Data
    public static class PythonSearchHit {
        private String documentId;
        private String documentName;
        private String nodeId;
        private Integer chunkIndex;
        private String content;
        private String headerPath;
        private Double score;
        private Double vectorScore;
        private Double rerankScore;
    }

    /** 管理端最终响应：回答用于验证生成效果，hits 用于验证检索和重排效果。 */
    @Data
    public static class SearchRes {
        private Long knowledgeBaseId;
        private String answer;
        private String prompt;
        private Boolean rerankDegraded;
        private List<SearchHitVo> hits;
    }
}
