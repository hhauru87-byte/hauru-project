package com.lzh.models.knowledge;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理端 RAG 检索调试服务。
 *
 * <p>Java 只验证 MySQL 中的业务范围；向量化、召回、重排和回答生成统一交给
 * Python，确保管理端测试与后续学生问答复用同一套 RAG 能力。</p>
 */
@Service
public class KnowledgeSearchService {
    private final JdbcTemplate jdbc;
    private final KnowledgePythonClient python;

    public KnowledgeSearchService(JdbcTemplate jdbc, KnowledgePythonClient python) {
        this.jdbc = jdbc;
        this.python = python;
    }

    /** 校验检索范围后调用 Python，并把字符串 ID 安全转换为前端使用的 Long。 */
    public KnowledgeModels.SearchRes search(KnowledgeModels.SearchReq req) {
        requireActiveKnowledgeBase(req.getKnowledgeBaseId());
        if (req.getDocumentId() != null) {
            requireIndexedDocument(req.getKnowledgeBaseId(), req.getDocumentId());
        }

        KnowledgeModels.PythonSearchReq pythonReq = new KnowledgeModels.PythonSearchReq();
        pythonReq.setKnowledgeBaseId(String.valueOf(req.getKnowledgeBaseId()));
        pythonReq.setDocumentId(req.getDocumentId() == null ? null : String.valueOf(req.getDocumentId()));
        pythonReq.setQuestion(req.getQuestion().trim());
        pythonReq.setLimit(req.getLimit());

        KnowledgeModels.PythonSearchRes pythonRes = python.search(pythonReq);
        if (!pythonReq.getKnowledgeBaseId().equals(pythonRes.getKnowledgeBaseId())) {
            throw unavailable("Python返回的知识库标识不一致");
        }

        List<KnowledgeModels.SearchHitVo> hits = new ArrayList<>();
        for (KnowledgeModels.PythonSearchHit item : pythonRes.getHits()) {
            KnowledgeModels.SearchHitVo hit = new KnowledgeModels.SearchHitVo();
            hit.setDocumentId(parseId(item.getDocumentId(), "文档"));
            hit.setDocumentName(item.getDocumentName());
            hit.setNodeId(item.getNodeId());
            hit.setChunkIndex(item.getChunkIndex());
            hit.setContent(item.getContent());
            hit.setHeaderPath(item.getHeaderPath());
            hit.setScore(item.getScore());
            hit.setVectorScore(item.getVectorScore());
            hit.setRerankScore(item.getRerankScore());
            hits.add(hit);
        }

        KnowledgeModels.SearchRes result = new KnowledgeModels.SearchRes();
        result.setKnowledgeBaseId(req.getKnowledgeBaseId());
        result.setAnswer(pythonRes.getAnswer());
        result.setPrompt(pythonRes.getPrompt());
        result.setRerankDegraded(pythonRes.getRerankDegraded());
        result.setHits(hits);
        return result;
    }

    /** 只有启用中的知识库可以参加检索。 */
    private void requireActiveKnowledgeBase(Long id) {
        List<String> statuses = jdbc.queryForList(
                "select status from knowledge_base where id=?", String.class, id);
        if (statuses.isEmpty()) throw invalid("知识库不存在");
        if (!"ACTIVE".equals(statuses.get(0))) throw invalid("知识库已停用，不能执行检索");
    }

    /** 指定文档时同时验证存在性、归属关系和索引完成状态。 */
    private void requireIndexedDocument(Long knowledgeBaseId, Long documentId) {
        List<KnowledgeModels.DocumentVo> documents = jdbc.query(
                "select * from knowledge_document where id=?",
                (rs, rowNum) -> {
                    KnowledgeModels.DocumentVo item = new KnowledgeModels.DocumentVo();
                    item.setId(rs.getLong("id"));
                    item.setKnowledgeBaseId(rs.getLong("knowledge_base_id"));
                    item.setIndexStatus(rs.getString("index_status"));
                    return item;
                }, documentId);
        if (documents.isEmpty()) throw invalid("知识库文档不存在");
        KnowledgeModels.DocumentVo document = documents.get(0);
        if (!knowledgeBaseId.equals(document.getKnowledgeBaseId())) {
            throw invalid("所选文档不属于当前知识库");
        }
        if (!"INDEXED".equals(document.getIndexStatus())) {
            throw invalid("只有已完成索引的文档才能参与检索");
        }
    }

    private Long parseId(String value, String label) {
        if (!StringUtils.hasText(value)) throw unavailable("Python返回的" + label + "标识为空");
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            throw unavailable("Python返回的" + label + "标识不合法");
        }
    }

    private BusinessException invalid(String message) {
        return BusinessException.of(CommonCode.PARAM_ERROR, message);
    }

    private BusinessException unavailable(String message) {
        return BusinessException.of(CommonCode.AI_CHAT_SERVICE_UNAVAILABLE, message);
    }
}
