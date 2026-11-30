package com.lzh.models.texttosql;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.UserContext;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 评测样本及其断言集合的维护边界。 */
@Service
public class TextToSqlEvalQuestionService {
    public static final String METADATA_KEY = "text_to_sql.eval.metadata";
    public static final String METADATA_PREFIX = "text_to_sql.eval.";
    private static final TypeReference<Map<String, Object>> JSON_MAP = new TypeReference<>() { };
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final TextToSqlRunService runService;

    public TextToSqlEvalQuestionService(
            JdbcTemplate jdbc, ObjectMapper json, TextToSqlRunService runService) {
        this.jdbc = jdbc;
        this.json = json;
        this.runService = runService;
    }

    public Map<String, Object> metadata() {
        List<String> legacyValues = jdbc.query("select v from sys_config where k=?",
                (rs, rowNum) -> rs.getString(1), METADATA_KEY);
        try {
            if (!legacyValues.isEmpty()) return json.readValue(legacyValues.get(0), JSON_MAP);
            Map<String, Object> result = new LinkedHashMap<>(json.readValue(
                    TextToSqlModuleInitializer.DEFAULT_EVAL_METADATA, JSON_MAP));
            List<Map<String, String>> entries = jdbc.query(
                    "select k,v from sys_config where k like ? order by k",
                    (rs, rowNum) -> Map.of("key", rs.getString("k"), "value", rs.getString("v")),
                    METADATA_PREFIX + "%");
            for (Map<String, String> entry : entries) {
                String key = entry.get("key").substring(METADATA_PREFIX.length());
                result.put(key, json.readValue(entry.get("value"), Object.class));
            }
            return result;
        } catch (Exception exception) {
            throw invalid("评测字典配置不是合法JSON");
        }
    }

    public PageResult<Map<String, Object>> page(
            int pageNum, int pageSize, String keyword, String businessId,
            String evalTarget, String sampleCategory, String sourceType, String status) {
        int page = Math.max(pageNum, 1), size = Math.min(Math.max(pageSize, 1), 100);
        String like = StringUtils.hasText(keyword) ? "%" + keyword.trim() + "%" : null;
        String normalizedBusinessId = trim(businessId);
        String normalizedEvalTarget = trim(evalTarget);
        String normalizedSampleCategory = trim(sampleCategory);
        String normalizedSourceType = trim(sourceType);
        String normalizedStatus = trim(status);
        Object[] filters = {like, like, normalizedBusinessId, normalizedBusinessId,
                normalizedEvalTarget, normalizedEvalTarget, normalizedSampleCategory, normalizedSampleCategory,
                normalizedSourceType, normalizedSourceType, normalizedStatus, normalizedStatus};
        Long total = jdbc.queryForObject("""
                select count(*) from text_to_sql_eval_question
                where (? is null or question like ?) and (? is null or business_id=?)
                  and (? is null or eval_target=?) and (? is null or sample_category=?)
                  and (? is null or source_type=?) and (? is null or status=?)
                """, Long.class, filters);
        List<Map<String, Object>> rows = total == null || total == 0 ? List.of() : jdbc.query("""
                select q.*,(select count(*) from text_to_sql_eval_assertion a where a.eval_question_id=q.id) assertion_count
                from text_to_sql_eval_question q
                where (? is null or question like ?) and (? is null or business_id=?)
                  and (? is null or eval_target=?) and (? is null or sample_category=?)
                  and (? is null or source_type=?) and (? is null or status=?)
                order by updated_at desc,id desc limit ? offset ?
                """, (rs, rowNum) -> mapRow(rs), concat(filters, size, (page - 1) * size));
        return new PageResult<>(page, size, total == null ? 0L : total, rows);
    }

    public Map<String, Object> detail(Long id) {
        Map<String, Object> result = new LinkedHashMap<>(question(id));
        result.put("assertions", jdbc.query("""
                select * from text_to_sql_eval_assertion where eval_question_id=? order by sort_order,id
                """, (rs, rowNum) -> mapRow(rs), id));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(TextToSqlOperationsModels.EvalQuestionRequest request) {
        validateStatus(request.status());
        validateAssertions(request.assertions());
        jdbc.update("""
                insert into text_to_sql_eval_question(question,business_id,business_name,eval_target,
                    sample_category,source_type,judge_note,remark,status,created_by,created_at,updated_at)
                values(?,?,?,?,?,'MANUAL',?,?,?,?,now(),now())
                """, request.question().trim(), request.businessId().trim(), request.businessName().trim(),
                request.evalTarget().trim(), request.sampleCategory().trim(), trim(request.judgeNote()),
                trim(request.remark()), request.status().trim().toUpperCase(Locale.ROOT), UserContext.getUserId());
        Long id = jdbc.queryForObject("select max(id) from text_to_sql_eval_question", Long.class);
        replaceAssertions(id, request.assertions());
        return id;
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TextToSqlOperationsModels.EvalQuestionRequest request) {
        question(id);
        validateStatus(request.status());
        validateAssertions(request.assertions());
        jdbc.update("""
                update text_to_sql_eval_question set question=?,business_id=?,business_name=?,eval_target=?,
                    sample_category=?,judge_note=?,remark=?,status=?,updated_at=now() where id=?
                """, request.question().trim(), request.businessId().trim(), request.businessName().trim(),
                request.evalTarget().trim(), request.sampleCategory().trim(), trim(request.judgeNote()),
                trim(request.remark()), request.status().trim().toUpperCase(Locale.ROOT), id);
        replaceAssertions(id, request.assertions());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createFromRun(Long runId) {
        Map<String, Object> run = runService.detail(runId);
        boolean regression = "INCORRECT".equals(run.get("feedback_result"));
        String sampleCategory = regression ? "REGRESSION" : "NORMAL";
        String sourceType = regression ? "FEEDBACK" : "RUN_HISTORY";
        String sampleStatus = "CANDIDATE";
        try {
            jdbc.update("""
                    insert into text_to_sql_eval_question(question,business_id,business_name,eval_target,
                        sample_category,source_type,source_run_id,source_conversation_id,generated_sql,
                        executed_sql,final_answer,feedback_result,feedback_error_type,feedback_comment,
                        status,created_by,created_at,updated_at)
                    values(?,?,?,'END_TO_END',?,?,?,?,?,?,?,?,?,?,?,?,now(),now())
                    """, run.get("final_question"), run.get("business_id"), run.get("business_name"),
                    sampleCategory, sourceType, runId,
                    run.get("conversation_id"), run.get("generated_sql"), run.get("executed_sql"),
                    run.get("final_answer"), run.get("feedback_result"), run.get("feedback_error_type"),
                    run.get("feedback_comment"), sampleStatus, UserContext.getUserId());
        } catch (DuplicateKeyException exception) {
            throw invalid("该运行记录已经沉淀为评测样本");
        }
        Long id = jdbc.queryForObject(
                "select id from text_to_sql_eval_question where source_run_id=?", Long.class, runId);
        List<TextToSqlOperationsModels.EvalAssertionRequest> assertions = new ArrayList<>();
        int sort = 1;
        if (run.get("business_id") != null) {
            assertions.add(assertion("business_id", "EQ", String.valueOf(run.get("business_id")),
                    "ROUTING_ERROR", sort++));
        }
        if (run.get("question_type") != null) {
            assertions.add(assertion("question_type", "EQ", String.valueOf(run.get("question_type")),
                    "ROUTING_ERROR", sort++));
        }
        if (run.get("sql_action") != null) {
            assertions.add(assertion("action", "EQ", String.valueOf(run.get("sql_action")),
                    "SQL_ACTION_ERROR", sort++));
        }
        Object tables = run.get("used_tables");
        if (tables instanceof List<?> list) {
            for (Object table : list) {
                assertions.add(assertion("used_tables", "CONTAINS", String.valueOf(table),
                        "TABLE_SELECTION_ERROR", sort++));
            }
        }
        replaceAssertions(id, assertions);
        return id;
    }

    public List<Map<String, Object>> activeByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        String placeholders = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        return jdbc.query("select * from text_to_sql_eval_question where status='ACTIVE' and id in ("
                + placeholders + ") order by id", (rs, rowNum) -> mapRow(rs), ids.toArray());
    }

    public List<Map<String, Object>> assertions(Long questionId) {
        return jdbc.query("select * from text_to_sql_eval_assertion where eval_question_id=? order by sort_order,id",
                (rs, rowNum) -> mapRow(rs), questionId);
    }

    private Map<String, Object> question(Long id) {
        return jdbc.query("select * from text_to_sql_eval_question where id=?",
                (rs, rowNum) -> mapRow(rs), id).stream().findFirst()
                .orElseThrow(() -> invalid("评测样本不存在"));
    }

    /** 有比较对象的操作符必须提供期望内容；空值判断本身不需要期望内容。 */
    private void validateAssertions(List<TextToSqlOperationsModels.EvalAssertionRequest> assertions) {
        if (assertions == null || assertions.isEmpty()) {
            throw invalid("至少需要一条评测断言");
        }
        for (TextToSqlOperationsModels.EvalAssertionRequest item : assertions) {
            String operator = trim(item.operator());
            if (operator == null) {
                throw invalid("请选择判断方式");
            }
            operator = operator.toUpperCase(Locale.ROOT);
            if (!List.of("EQ", "NE", "CONTAINS", "NOT_CONTAINS", "IS_EMPTY", "IS_NOT_EMPTY")
                    .contains(operator)) {
                throw invalid("不支持的断言判断方式");
            }
            if (!List.of("IS_EMPTY", "IS_NOT_EMPTY").contains(operator)
                    && trim(item.expectedValue()) == null) {
                throw invalid("当前判断方式必须填写期望内容");
            }
        }
    }
    private void replaceAssertions(
            Long questionId, List<TextToSqlOperationsModels.EvalAssertionRequest> assertions) {
        jdbc.update("delete from text_to_sql_eval_assertion where eval_question_id=?", questionId);
        int fallbackSort = 1;
        for (TextToSqlOperationsModels.EvalAssertionRequest item : assertions) {
            jdbc.update("""
                    insert into text_to_sql_eval_assertion(eval_question_id,actual_key,operator,expected_value,
                        required,weight,failure_type,reference_answer,key_points,forbidden_points,min_score,
                        sort_order,remark,created_at,updated_at)
                    values(?,?,?,?,?,?,?,?,?,?,?,?,?,now(),now())
                    """, questionId, item.actualKey().trim(), item.operator().trim().toUpperCase(Locale.ROOT),
                    trim(item.expectedValue()), item.required() == null || item.required(),
                    item.weight() == null ? BigDecimal.ONE : item.weight(), item.failureType().trim(),
                    trim(item.referenceAnswer()), trim(item.keyPoints()), trim(item.forbiddenPoints()),
                    item.minScore(), item.sortOrder() == null ? fallbackSort : item.sortOrder(), trim(item.remark()));
            fallbackSort++;
        }
    }

    private TextToSqlOperationsModels.EvalAssertionRequest assertion(
            String key, String operator, String expected, String failureType, int sort) {
        return new TextToSqlOperationsModels.EvalAssertionRequest(
                key, operator, expected, true, BigDecimal.ONE, failureType,
                null, null, null, null, sort, null);
    }

    private void validateStatus(String status) {
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!List.of("ACTIVE", "DISABLED", "CANDIDATE").contains(normalized)) {
            throw invalid("样本状态只能是ACTIVE、DISABLED或CANDIDATE");
        }
    }

    private static Map<String, Object> mapRow(ResultSet rs) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        var metadata = rs.getMetaData();
        for (int i = 1; i <= metadata.getColumnCount(); i++) {
            row.put(metadata.getColumnLabel(i), rs.getObject(i));
        }
        return row;
    }
    private static Object[] concat(Object[] values, Object... tail) {
        Object[] result = java.util.Arrays.copyOf(values, values.length + tail.length);
        System.arraycopy(tail, 0, result, values.length, tail.length);
        return result;
    }
    private static String trim(String value) { return StringUtils.hasText(value) ? value.trim() : null; }
    private static BusinessException invalid(String message) {
        return BusinessException.of(CommonCode.PARAM_ERROR, message);
    }
}











