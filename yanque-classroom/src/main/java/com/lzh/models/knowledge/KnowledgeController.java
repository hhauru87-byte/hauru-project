package com.lzh.models.knowledge;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/** AI 知识库和知识文档 RESTful 管理接口。 */
@RestController
public class KnowledgeController {
    private final KnowledgeService service;
    public KnowledgeController(KnowledgeService service) { this.service = service; }

    @GetMapping("/api/knowledgeBases")
    @RequirePermission(PermissionCodes.KNOWLEDGE_BASE_READ)
    public ApiResponse<PageResult<KnowledgeModels.KnowledgeBaseVo>> query(KnowledgeModels.QueryReq req) {
        return ApiResponse.success(service.query(req));
    }

    @GetMapping("/api/knowledgeBases/{id}")
    @RequirePermission(PermissionCodes.KNOWLEDGE_BASE_READ)
    public ApiResponse<KnowledgeModels.KnowledgeBaseVo> get(@PathVariable Long id) {
        return ApiResponse.success(service.get(id));
    }

    @PostMapping("/api/knowledgeBases")
    @RequirePermission(PermissionCodes.KNOWLEDGE_BASE_WRITE)
    public ApiResponse<Long> create(@Valid @RequestBody KnowledgeModels.SaveReq req) {
        return ApiResponse.success(service.create(req));
    }

    @PutMapping("/api/knowledgeBases/{id}")
    @RequirePermission(PermissionCodes.KNOWLEDGE_BASE_WRITE)
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody KnowledgeModels.SaveReq req) {
        service.update(id, req);
        return ApiResponse.success();
    }

    @DeleteMapping("/api/knowledgeBases/{id}")
    @RequirePermission(PermissionCodes.KNOWLEDGE_BASE_DELETE)
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.success();
    }

    @GetMapping("/api/knowledgeBases/{knowledgeBaseId}/documents")
    @RequirePermission(PermissionCodes.KNOWLEDGE_DOCUMENT_READ)
    public ApiResponse<List<KnowledgeModels.DocumentVo>> documents(@PathVariable Long knowledgeBaseId) {
        return ApiResponse.success(service.documents(knowledgeBaseId));
    }

    @PostMapping("/api/knowledgeBases/{knowledgeBaseId}/documents/index")
    @RequirePermission(PermissionCodes.KNOWLEDGE_DOCUMENT_INDEX)
    public ApiResponse<Long> index(@PathVariable Long knowledgeBaseId,
                                   @Valid @RequestBody KnowledgeModels.IndexDocumentReq req) {
        return ApiResponse.success(service.indexDocument(knowledgeBaseId, req));
    }

    @PostMapping("/api/knowledgeDocuments/{documentId}/reindex")
    @RequirePermission(PermissionCodes.KNOWLEDGE_DOCUMENT_INDEX)
    public ApiResponse<Void> reindex(@PathVariable Long documentId) {
        service.reindex(documentId);
        return ApiResponse.success();
    }

    @GetMapping("/api/knowledgeDocuments/{documentId}/download-url")
    @RequirePermission(PermissionCodes.KNOWLEDGE_DOCUMENT_READ)
    public ApiResponse<Map<String, String>> downloadUrl(@PathVariable Long documentId) {
        return ApiResponse.success(Map.of("downloadUrl", service.downloadUrl(documentId)));
    }

    @GetMapping("/api/knowledgeDocuments/{documentId}/chunks")
    @RequirePermission(PermissionCodes.KNOWLEDGE_DOCUMENT_READ)
    public ApiResponse<KnowledgeModels.ChunkPageVo> chunks(@PathVariable Long documentId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(service.chunks(documentId, pageNum, pageSize));
    }

    @DeleteMapping("/api/knowledgeDocuments/{documentId}")
    @RequirePermission(PermissionCodes.KNOWLEDGE_DOCUMENT_DELETE)
    public ApiResponse<Void> deleteDocument(@PathVariable Long documentId) {
        service.deleteDocument(documentId);
        return ApiResponse.success();
    }
}