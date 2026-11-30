package com.lzh.models.prompt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.RedisUtil;
import com.lzh.comon.util.UserContext;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import java.time.Duration;
import java.sql.*;
import java.util.*;
import java.util.regex.*;

/** 提示词模板、不可变版本以及发布/回滚业务。 */
@Slf4j
@Service
public class PromptService {
    private static final String ACTIVE_CACHE_PREFIX = "yanque:prompt:active:";
    private static final Duration ACTIVE_CACHE_TTL = Duration.ofMinutes(10);
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*}}");
    private final JdbcTemplate jdbc; private final ObjectMapper objectMapper; private final RedisUtil redis;
    public PromptService(JdbcTemplate jdbc, ObjectMapper objectMapper, RedisUtil redis) {
        this.jdbc = jdbc; this.objectMapper = objectMapper; this.redis = redis;
    }

    public PageResult<PromptModels.TemplateVo> query(PromptModels.QueryReq req) {
        String keyword = like(req.getKeyword()), agent = trimToNull(req.getAgentCode());
        String status = normalizeStatus(req.getStatus(), false);
        long total = jdbc.queryForObject("""
                select count(*) from prompt_template t
                where (? is null or t.code like ? or t.name like ? or coalesce(t.description,'') like ?)
                  and (? is null or t.agent_code=?) and (? is null or t.status=?)
                """, Long.class, keyword, keyword, keyword, keyword, agent, agent, status, status);
        List<PromptModels.TemplateVo> list = total == 0 ? List.of() : jdbc.query("""
                select t.*,av.version_no active_version_no,
                       (select count(*) from prompt_template_version v where v.template_id=t.id) version_count
                from prompt_template t left join prompt_template_version av on av.id=t.active_version_id
                where (? is null or t.code like ? or t.name like ? or coalesce(t.description,'') like ?)
                  and (? is null or t.agent_code=?) and (? is null or t.status=?)
                order by t.update_time desc,t.id desc limit ? offset ?
                """, templateMapper(), keyword, keyword, keyword, keyword, agent, agent, status, status, req.size(), req.offset());
        return new PageResult<>(req.page(), req.size(), total, list);
    }

    public PromptModels.TemplateVo get(Long id) {
        return jdbc.query("""
                select t.*,av.version_no active_version_no,
                       (select count(*) from prompt_template_version v where v.template_id=t.id) version_count
                from prompt_template t left join prompt_template_version av on av.id=t.active_version_id where t.id=?
                """, templateMapper(), id).stream().findFirst().orElseThrow(() -> invalid("提示词模板不存在"));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(PromptModels.CreateReq req) {
        Long userId = UserContext.getUserId(); String code = req.getCode().trim();
        String variables = normalizeVariables(req.getContent(), req.getVariables());
        try {
            jdbc.update("""
                    insert into prompt_template(code,name,agent_code,description,status,active_version_id,
                                                create_by,create_time,update_by,update_time)
                    values(?,?,?,?,?,null,?,now(),?,now())
                    """, code, req.getName().trim(), req.getAgentCode().trim(), trimToNull(req.getDescription()),
                    normalizeStatus(req.getStatus(), true), userId, userId);
            Long templateId = jdbc.queryForObject("select id from prompt_template where code=?", Long.class, code);
            Long versionId = insertVersion(templateId, 1, req.getContent().trim(), variables,
                    trimToNull(req.getChangeNote()), userId);
            if (Boolean.TRUE.equals(req.getPublishNow())) publishInternal(templateId, versionId, userId);
            evictAfterCommit(req.getAgentCode(), code);
            return templateId;
        } catch (DuplicateKeyException exception) { throw invalid("提示词编码已存在"); }
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, PromptModels.UpdateReq req) {
        PromptModels.TemplateVo old = get(id);
        jdbc.update("""
                update prompt_template set name=?,agent_code=?,description=?,status=?,update_by=?,update_time=now() where id=?
                """, req.getName().trim(), req.getAgentCode().trim(), trimToNull(req.getDescription()),
                normalizeStatus(req.getStatus(), true), UserContext.getUserId(), id);
        evictAfterCommit(old.getAgentCode(), old.getCode());
        evictAfterCommit(req.getAgentCode(), old.getCode());
    }

    public List<PromptModels.VersionVo> versions(Long templateId) {
        PromptModels.TemplateVo template = get(templateId);
        return jdbc.query("""
                select v.*,case when v.id=? then true else false end active
                from prompt_template_version v where v.template_id=? order by v.version_no desc
                """, versionMapper(), template.getActiveVersionId(), templateId);
    }

    public PromptModels.VersionVo version(Long templateId, Long versionId) {
        PromptModels.TemplateVo template = get(templateId);
        return jdbc.query("""
                select v.*,case when v.id=? then true else false end active
                from prompt_template_version v where v.template_id=? and v.id=?
                """, versionMapper(), template.getActiveVersionId(), templateId, versionId)
                .stream().findFirst().orElseThrow(() -> invalid("提示词版本不存在"));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createVersion(Long templateId, PromptModels.VersionCreateReq req) {
        // 锁住模板行，保证两个管理员同时新增版本时不会生成重复的 version_no。
        List<Long> locked = jdbc.query("select id from prompt_template where id=? for update",
                (rs, rowNum) -> rs.getLong("id"), templateId);
        if (locked.isEmpty()) throw invalid("提示词模板不存在");
        Integer next = jdbc.queryForObject("select coalesce(max(version_no),0)+1 from prompt_template_version where template_id=?",
                Integer.class, templateId);
        Long id = insertVersion(templateId, next, req.getContent().trim(),
                normalizeVariables(req.getContent(), req.getVariables()), trimToNull(req.getChangeNote()), UserContext.getUserId());
        jdbc.update("update prompt_template set update_by=?,update_time=now() where id=?", UserContext.getUserId(), templateId);
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void publish(Long templateId, PromptModels.PublishReq req) {
        PromptModels.TemplateVo template = get(templateId);
        if (!"ENABLED".equals(template.getStatus())) throw invalid("停用模板不能发布版本，请先启用模板");
        version(templateId, req.getVersionId()); publishInternal(templateId, req.getVersionId(), UserContext.getUserId());
        evictAfterCommit(template.getAgentCode(), template.getCode());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long templateId) {
        PromptModels.TemplateVo template = get(templateId);
        if (template.getActiveVersionId() != null) throw invalid("已发布模板不能删除，请停用并保留版本历史");
        jdbc.update("delete from prompt_template where id=?", templateId);
        evictAfterCommit(template.getAgentCode(), template.getCode());
    }

    public PromptModels.ActivePromptVo active(String agentCode, String code) {
        String cleanAgent = agentCode.trim(), cleanCode = code.trim();
        String cacheKey = activeCacheKey(cleanAgent, cleanCode);
        try {
            String cached = redis.get(cacheKey);
            if (StringUtils.hasText(cached)) {
                return objectMapper.readValue(cached, PromptModels.ActivePromptVo.class);
            }
        } catch (Exception exception) {
            log.warn("读取提示词缓存失败，降级查询MySQL，key={}", cacheKey);
        }

        PromptModels.ActivePromptVo activePrompt = jdbc.query("""
                select t.id template_id,t.code,t.name,t.agent_code,v.id version_id,v.version_no,
                       v.content,cast(v.variables as char) variables,t.update_time published_at
                from prompt_template t join prompt_template_version v on v.id=t.active_version_id
                where t.agent_code=? and t.code=? and t.status='ENABLED'
                """, (rs, rowNum) -> {
                    PromptModels.ActivePromptVo vo = new PromptModels.ActivePromptVo();
                    vo.setTemplateId(rs.getLong("template_id")); vo.setCode(rs.getString("code")); vo.setName(rs.getString("name"));
                    vo.setAgentCode(rs.getString("agent_code")); vo.setVersionId(rs.getLong("version_id")); vo.setVersionNo(rs.getInt("version_no"));
                    vo.setContent(rs.getString("content")); vo.setVariables(rs.getString("variables"));
                    vo.setPublishedAt(rs.getTimestamp("published_at").toLocalDateTime()); return vo;
                }, cleanAgent, cleanCode).stream().findFirst()
                .orElseThrow(() -> invalid("没有找到已启用且已发布的提示词"));
        try {
            redis.set(cacheKey, objectMapper.writeValueAsString(activePrompt), ACTIVE_CACHE_TTL);
        } catch (Exception exception) {
            log.warn("写入提示词缓存失败，本次仍返回MySQL结果，key={}", cacheKey);
        }
        return activePrompt;
    }

    private Long insertVersion(Long templateId, int versionNo, String content, String variables, String changeNote, Long userId) {
        jdbc.update("""
                insert into prompt_template_version(template_id,version_no,content,variables,change_note,create_by,create_time,update_time)
                values(?,?,?,?,?,?,now(),now())
                """, templateId, versionNo, content, variables, changeNote, userId);
        return jdbc.queryForObject("select id from prompt_template_version where template_id=? and version_no=?",
                Long.class, templateId, versionNo);
    }
    private void publishInternal(Long templateId, Long versionId, Long userId) {
        jdbc.update("update prompt_template set active_version_id=?,update_by=?,update_time=now() where id=?", versionId, userId, templateId);
    }

    /** 事务提交后删除缓存，避免并发请求在提交前重新写入旧版本。 */
    private void evictAfterCommit(String agentCode, String code) {
        Runnable action = () -> {
            String key = activeCacheKey(agentCode.trim(), code.trim());
            try { redis.delete(key); }
            catch (RuntimeException exception) {
                log.warn("删除提示词缓存失败，缓存会在TTL到期后自动刷新，key={}", key);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { action.run(); }
            });
        } else {
            action.run();
        }
    }

    private String activeCacheKey(String agentCode, String code) {
        return ACTIVE_CACHE_PREFIX + agentCode + ":" + code;
    }

    /** 校验变量 JSON，并确保正文中的每个占位符都有定义；留空时自动推导。 */
    private String normalizeVariables(String content, String rawVariables) {
        Set<String> placeholders = new LinkedHashSet<>(); Matcher matcher = VARIABLE_PATTERN.matcher(content);
        while (matcher.find()) placeholders.add(matcher.group(1));
        if (!StringUtils.hasText(rawVariables)) {
            try { return objectMapper.writeValueAsString(placeholders); }
            catch (Exception exception) { throw invalid("提示词变量生成失败"); }
        }
        try {
            JsonNode root = objectMapper.readTree(rawVariables);
            if (!root.isArray() && !root.isObject()) throw invalid("变量定义必须是JSON对象或字符串数组");
            Set<String> defined = new HashSet<>();
            if (root.isObject()) root.fieldNames().forEachRemaining(defined::add);
            else root.forEach(node -> { if (node.isTextual()) defined.add(node.asText()); });
            Set<String> missing = new LinkedHashSet<>(placeholders); missing.removeAll(defined);
            if (!missing.isEmpty()) throw invalid("变量定义缺少：" + String.join("、", missing));
            return objectMapper.writeValueAsString(root);
        } catch (BusinessException exception) { throw exception; }
        catch (Exception exception) { throw invalid("变量定义不是合法JSON"); }
    }

    private RowMapper<PromptModels.TemplateVo> templateMapper() {
        return (rs, rowNum) -> {
            PromptModels.TemplateVo vo = new PromptModels.TemplateVo();
            vo.setId(rs.getLong("id")); vo.setCode(rs.getString("code")); vo.setName(rs.getString("name"));
            vo.setAgentCode(rs.getString("agent_code")); vo.setDescription(rs.getString("description")); vo.setStatus(rs.getString("status"));
            vo.setActiveVersionId(nullableLong(rs,"active_version_id")); vo.setActiveVersionNo(nullableInt(rs,"active_version_no"));
            vo.setVersionCount(rs.getInt("version_count")); vo.setCreateBy(nullableLong(rs,"create_by"));
            vo.setCreateTime(rs.getTimestamp("create_time").toLocalDateTime()); vo.setUpdateBy(nullableLong(rs,"update_by"));
            vo.setUpdateTime(rs.getTimestamp("update_time").toLocalDateTime()); return vo;
        };
    }
    private RowMapper<PromptModels.VersionVo> versionMapper() {
        return (rs, rowNum) -> {
            PromptModels.VersionVo vo = new PromptModels.VersionVo();
            vo.setId(rs.getLong("id")); vo.setTemplateId(rs.getLong("template_id")); vo.setVersionNo(rs.getInt("version_no"));
            vo.setContent(rs.getString("content")); vo.setVariables(rs.getString("variables")); vo.setChangeNote(rs.getString("change_note"));
            vo.setActive(rs.getBoolean("active")); vo.setCreateBy(nullableLong(rs,"create_by"));
            vo.setCreateTime(rs.getTimestamp("create_time").toLocalDateTime()); vo.setUpdateTime(rs.getTimestamp("update_time").toLocalDateTime()); return vo;
        };
    }
    private static Long nullableLong(ResultSet rs,String c) throws SQLException { long v=rs.getLong(c); return rs.wasNull()?null:v; }
    private static Integer nullableInt(ResultSet rs,String c) throws SQLException { int v=rs.getInt(c); return rs.wasNull()?null:v; }
    private String normalizeStatus(String status,boolean required) {
        if (!StringUtils.hasText(status)) return required?"ENABLED":null;
        String value=status.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ENABLED","DISABLED").contains(value)) throw invalid("状态只能是ENABLED或DISABLED"); return value;
    }
    private String like(String value) { String text=trimToNull(value); return text==null?null:"%"+text+"%"; }
    private String trimToNull(String value) { return StringUtils.hasText(value)?value.trim():null; }
    private BusinessException invalid(String message) { return BusinessException.of(CommonCode.PARAM_ERROR,message); }
}
