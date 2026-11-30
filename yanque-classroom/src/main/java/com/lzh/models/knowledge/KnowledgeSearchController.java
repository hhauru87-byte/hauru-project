package com.lzh.models.knowledge;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 管理端知识库检索质量测试接口。 */
@RestController
public class KnowledgeSearchController {
    private final KnowledgeSearchService service;

    public KnowledgeSearchController(KnowledgeSearchService service) {
        this.service = service;
    }

    /** 返回最终回答以及用于生成回答的重排后 chunk，方便人工核对 RAG 效果。 */
    @PostMapping("/api/knowledgeSearch/search")
    @RequirePermission(PermissionCodes.KNOWLEDGE_SEARCH_EXECUTE)
    public ApiResponse<KnowledgeModels.SearchRes> search(
            @Valid @RequestBody KnowledgeModels.SearchReq req) {
        return ApiResponse.success(service.search(req));
    }
}
