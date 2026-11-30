package com.lzh.models.knowledge;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.TosPreSignedUrlService;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.time.LocalDateTime;
import java.util.*;

/**
 * AI 知识库业务服务。
 *
 * <p>MySQL 保存知识库、文档与索引状态；TOS 保存原文件；Python 使用 LlamaIndex
 * 将 Document 切成 Node，并把正文、metadata 和向量写入 Milvus。</p>
 */
@Service
public class KnowledgeService {
    private static final long MAX_MARKDOWN_BYTES = 20L * 1024 * 1024;
    private final JdbcTemplate jdbc;
    private final TosPreSignedUrlService tos;
    private final KnowledgePythonClient python;

    public KnowledgeService(JdbcTemplate jdbc, TosPreSignedUrlService tos, KnowledgePythonClient python) {
        this.jdbc = jdbc;
        this.tos = tos;
        this.python = python;
    }

    /** 分页查询知识库，同时统计文档数和完成索引的文档数。 */
    public PageResult<KnowledgeModels.KnowledgeBaseVo> query(KnowledgeModels.QueryReq req) {
        String keyword = StringUtils.hasText(req.getKeyword()) ? "%" + req.getKeyword().trim() + "%" : "%";
        String status = normalizeStatus(req.getStatus(), false);
        long total = jdbc.queryForObject("""
                select count(*) from knowledge_base
                where (knowledge_base_name like ? or coalesce(description,'') like ?)
                  and (? is null or status=?)
                """, Long.class, keyword, keyword, status, status);
        List<KnowledgeModels.KnowledgeBaseVo> list = total == 0 ? List.of() : jdbc.query("""
                select kb.id,kb.knowledge_base_name,kb.description,kb.status,
                       count(kd.id) document_count,
                       coalesce(sum(case when kd.index_status='INDEXED' then 1 else 0 end),0) indexed_document_count,
                       kb.created_at,kb.updated_at
                from knowledge_base kb left join knowledge_document kd on kd.knowledge_base_id=kb.id
                where (kb.knowledge_base_name like ? or coalesce(kb.description,'') like ?)
                  and (? is null or kb.status=?)
                group by kb.id order by kb.updated_at desc,kb.id desc limit ? offset ?
                """, new BeanPropertyRowMapper<>(KnowledgeModels.KnowledgeBaseVo.class),
                keyword, keyword, status, status, req.size(), req.offset());
        return new PageResult<>(req.page(), req.size(), total, list);
    }

    /** 查询单个知识库。 */
    public KnowledgeModels.KnowledgeBaseVo get(Long id) {
        return jdbc.query("""
                select kb.id,kb.knowledge_base_name,kb.description,kb.status,
                       count(kd.id) document_count,
                       coalesce(sum(case when kd.index_status='INDEXED' then 1 else 0 end),0) indexed_document_count,
                       kb.created_at,kb.updated_at
                from knowledge_base kb left join knowledge_document kd on kd.knowledge_base_id=kb.id
                where kb.id=? group by kb.id
                """, new BeanPropertyRowMapper<>(KnowledgeModels.KnowledgeBaseVo.class), id)
                .stream().findFirst().orElseThrow(() -> invalid("知识库不存在"));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(KnowledgeModels.SaveReq req) {
        try {
            jdbc.update("insert into knowledge_base(knowledge_base_name,description,status,created_at,updated_at) values(?,?,?,?,?)",
                    req.getKnowledgeBaseName().trim(), trimToNull(req.getDescription()),
                    normalizeStatus(req.getStatus(), true), LocalDateTime.now(), LocalDateTime.now());
            return jdbc.queryForObject("select id from knowledge_base where knowledge_base_name=?", Long.class,
                    req.getKnowledgeBaseName().trim());
        } catch (DuplicateKeyException exception) {
            throw invalid("知识库名称已存在");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, KnowledgeModels.SaveReq req) {
        get(id);
        try {
            jdbc.update("update knowledge_base set knowledge_base_name=?,description=?,status=?,updated_at=now() where id=?",
                    req.getKnowledgeBaseName().trim(), trimToNull(req.getDescription()),
                    normalizeStatus(req.getStatus(), true), id);
        } catch (DuplicateKeyException exception) {
            throw invalid("知识库名称已存在");
        }
    }

    /** 有文档时拒绝删除，避免 Milvus 中留下失去归属的向量。 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        get(id);
        Long count = jdbc.queryForObject("select count(*) from knowledge_document where knowledge_base_id=?",
                Long.class, id);
        if (count != null && count > 0) throw invalid("知识库中仍有文档，请先删除文档");
        jdbc.update("delete from knowledge_base where id=?", id);
    }

    /** 查询指定知识库的所有文档及当前索引状态。 */
    public List<KnowledgeModels.DocumentVo> documents(Long knowledgeBaseId) {
        get(knowledgeBaseId);
        return jdbc.query("select * from knowledge_document where knowledge_base_id=? order by created_at desc,id desc",
                new BeanPropertyRowMapper<>(KnowledgeModels.DocumentVo.class), knowledgeBaseId);
    }

    /**
     * 浏览器直传 TOS 后建立 PENDING 记录，再触发 Python 入库。
     * Python 网络调用不放入数据库长事务，避免外部服务慢时占用数据库连接。
     */
    public Long indexDocument(Long knowledgeBaseId, KnowledgeModels.IndexDocumentReq req) {
        if (!"ACTIVE".equals(get(knowledgeBaseId).getStatus())) throw invalid("停用的知识库不能新增文档");
        validateMarkdown(knowledgeBaseId, req);
        Integer nextVersion = jdbc.queryForObject("""
                select coalesce(max(version),0)+1 from knowledge_document
                where knowledge_base_id=? and document_name=?
                """, Integer.class, knowledgeBaseId, req.getDocumentName().trim());
        jdbc.update("""
                insert into knowledge_document(knowledge_base_id,document_name,object_key,file_size,version,
                                               index_status,chunk_count,created_at,updated_at)
                values(?,?,?,?,?,'PENDING',0,now(),now())
                """, knowledgeBaseId, req.getDocumentName().trim(), req.getObjectKey().trim(),
                req.getFileSize(), nextVersion);
        Long id = jdbc.queryForObject("select id from knowledge_document where object_key=?",
                Long.class, req.getObjectKey().trim());
        doIndex(requiredDocument(id));
        return id;
    }

    /** FAILED、PENDING 或 INDEXED 文档都可重新入库，INDEXING 状态不可重复执行。 */
    public void reindex(Long documentId) {
        doIndex(requiredDocument(documentId));
    }

    /** 只有成功索引的文档才有可查看的 Node。 */
    public KnowledgeModels.ChunkPageVo chunks(Long documentId, int pageNum, int pageSize) {
        KnowledgeModels.DocumentVo doc = requiredDocument(documentId);
        if (!"INDEXED".equals(doc.getIndexStatus())) throw invalid("只有已完成索引的文档才能查看切块");
        return python.chunks(doc.getKnowledgeBaseId(), documentId,
                Math.max(1, pageNum), Math.max(1, Math.min(100, pageSize)));
    }

    /** 下载地址短时有效，前端不保存永久公开 URL。 */
    public String downloadUrl(Long documentId) {
        return tos.createDownloadUrl(requiredDocument(documentId).getObjectKey()).getDownloadUrl();
    }

    /** Python 先清理向量，成功后 Java 再删除 MySQL 文档记录。 */
    public void deleteDocument(Long documentId) {
        KnowledgeModels.DocumentVo doc = requiredDocument(documentId);
        if ("INDEXING".equals(doc.getIndexStatus())) throw invalid("文档正在入库，暂时不能删除");
        KnowledgeModels.PythonDeleteReq req = new KnowledgeModels.PythonDeleteReq();
        req.setKnowledgeBaseId(String.valueOf(doc.getKnowledgeBaseId()));
        req.setDocumentId(String.valueOf(documentId));
        python.delete(req);
        jdbc.update("delete from knowledge_document where id=?", documentId);
    }

    /**
     * 索引状态机：旧状态 -> INDEXING -> INDEXED/FAILED。
     * 更新条件包含旧状态，可阻止两个并发请求重复索引同一文档。
     */
    private void doIndex(KnowledgeModels.DocumentVo doc) {
        if ("INDEXING".equals(doc.getIndexStatus())) throw invalid("文档正在入库，请勿重复操作");
        int changed = jdbc.update("""
                update knowledge_document set index_status='INDEXING',error_message=null,updated_at=now()
                where id=? and index_status=?
                """, doc.getId(), doc.getIndexStatus());
        if (changed != 1) throw invalid("文档状态已变化，请刷新后重试");

        try {
            KnowledgeModels.PythonIndexReq req = new KnowledgeModels.PythonIndexReq();
            req.setKnowledgeBaseId(String.valueOf(doc.getKnowledgeBaseId()));
            req.setDocumentId(String.valueOf(doc.getId()));
            req.setDocumentName(doc.getDocumentName());
            req.setVersion(doc.getVersion());
            req.setDownloadUrl(tos.createDownloadUrl(doc.getObjectKey()).getDownloadUrl());
            KnowledgeModels.PythonIndexRes result = python.index(req);
            if (!req.getKnowledgeBaseId().equals(result.getKnowledgeBaseId())
                    || !req.getDocumentId().equals(result.getDocumentId())) {
                throw invalid("Python返回的知识库或文档标识不一致");
            }
            jdbc.update("""
                    update knowledge_document set index_status='INDEXED',chunk_count=?,vector_dim=?,
                                                  error_message=null,indexed_at=now(),updated_at=now()
                    where id=? and index_status='INDEXING'
                    """, result.getChunkCount(), result.getVectorDim(), doc.getId());
        } catch (RuntimeException exception) {
            jdbc.update("""
                    update knowledge_document set index_status='FAILED',error_message=?,updated_at=now()
                    where id=? and index_status='INDEXING'
                    """, safeError(exception), doc.getId());
            throw exception;
        }
    }

    private KnowledgeModels.DocumentVo requiredDocument(Long id) {
        return jdbc.query("select * from knowledge_document where id=?",
                new BeanPropertyRowMapper<>(KnowledgeModels.DocumentVo.class), id)
                .stream().findFirst().orElseThrow(() -> invalid("知识库文档不存在"));
    }

    /** 第一版按教学文档要求只接收 .md，并验证对象确实位于当前知识库目录。 */
    private void validateMarkdown(Long knowledgeBaseId, KnowledgeModels.IndexDocumentReq req) {
        if (!req.getDocumentName().trim().toLowerCase(Locale.ROOT).endsWith(".md")) {
            throw invalid("知识库第一版只支持Markdown（.md）文档");
        }
        if (req.getFileSize() > MAX_MARKDOWN_BYTES) throw invalid("Markdown文档不能超过20MB");
        String prefix = TosPreSignedUrlService.KNOWLEDGE_BASE_PREFIX + knowledgeBaseId + "/";
        if (!req.getObjectKey().trim().startsWith(prefix)) {
            throw invalid("文档必须上传到当前知识库的专属TOS目录");
        }
    }

    private String normalizeStatus(String value, boolean defaultActive) {
        if (!StringUtils.hasText(value)) return defaultActive ? "ACTIVE" : null;
        String status = value.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ACTIVE", "INACTIVE").contains(status)) throw invalid("知识库状态不合法");
        return status;
    }

    private String trimToNull(String value) { return StringUtils.hasText(value) ? value.trim() : null; }

    /** 失败原因只保存简短业务信息，不把内部堆栈和预签名 URL 写进数据库。 */
    private String safeError(RuntimeException exception) {
        String message = StringUtils.hasText(exception.getMessage()) ? exception.getMessage() : "文档入库失败";
        message = message.replaceAll("[\\r\\n\\t]+", " ");
        return message.substring(0, Math.min(500, message.length()));
    }

    private BusinessException invalid(String message) {
        return BusinessException.of(CommonCode.PARAM_ERROR, message);
    }
}