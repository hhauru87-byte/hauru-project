package com.lzh.models.texttosql;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.UserContext;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 数据分析运行的持久化边界：生命周期、节点轨迹、查询和人工反馈。 */
@Service
public class TextToSqlRunService {
    private static final TypeReference<Object> JSON_OBJECT = new TypeReference<>() { };
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public TextToSqlRunService(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public Long start(String conversationId, String question, String sourceType, Long userId) {
        jdbc.update("""
                insert into text_to_sql_run(conversation_id,source_type,original_question,final_question,
                                            status,interrupted,created_by,created_at,updated_at)
                values(?,?,?,?,'RUNNING',0,?,now(),now())
                """, conversationId, sourceType, question, question, userId);
        return jdbc.queryForObject(
                "select id from text_to_sql_run where conversation_id=?", Long.class, conversationId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void complete(Long runId, String finalQuestion, TextToSqlModels.RouteResponse response) {
        String status = Boolean.TRUE.equals(response.interrupted()) ? "INTERRUPTED" : "COMPLETED";
        List<Map<String, Object>> sample = response.rows() == null
                ? List.of() : response.rows().stream().limit(20).toList();
        Map<String, Object> finalState = response.stateHistory() == null || response.stateHistory().isEmpty()
                ? Map.of() : response.stateHistory().get(response.stateHistory().size() - 1);
        jdbc.update("""
                update text_to_sql_run set final_question=?,question_type=?,business_id=?,business_name=?,
                    status=?,interrupted=?,sql_action=?,generated_sql=?,executed_sql=?,used_tables=?,used_fields=?,
                    query_columns=?,query_rows_sample=?,query_row_count=?,analysis_summary=?,analysis_json=?,
                    final_answer=?,state_snapshot_json=?,updated_at=now() where id=?
                """, finalQuestion, response.questionType(), response.businessId(), response.businessName(),
                status, Boolean.TRUE.equals(response.interrupted()), response.action(), response.sql(),
                response.executedSql(), write(response.usedTables()), write(response.usedFields()),
                write(response.columns()), write(sample), response.rowCount(), analysisSummary(response.analysis()),
                write(response.analysis()), response.finalAnswer(), write(finalState), runId);
        saveSteps(runId, response.conversationId(), response.stateHistory());
    }

    public void fail(Long runId, String message) {
        jdbc.update("""
                update text_to_sql_run set status='FAILED',interrupted=0,execution_error=?,
                    final_answer=?,updated_at=now() where id=?
                """, message, "数据分析失败：" + message, runId);
    }

    public Map<String, Object> byConversation(String conversationId) {
        return jdbc.query("select * from text_to_sql_run where conversation_id=?",
                (rs, rowNum) -> row(rs), conversationId).stream().findFirst()
                .orElseThrow(() -> invalid("运行记录不存在"));
    }

    public PageResult<Map<String, Object>> page(
            int pageNum, int pageSize, String keyword, String conversationId,
            String businessId, String questionType, String status, String sqlAction,
            Boolean clarified, String feedbackResult, String sourceType) {
        int page = Math.max(pageNum, 1), size = Math.min(Math.max(pageSize, 1), 100);
        String like = StringUtils.hasText(keyword) ? "%" + keyword.trim() + "%" : null;
        String source = StringUtils.hasText(sourceType) ? sourceType.trim().toUpperCase(Locale.ROOT) : "USER";
        String clarifiedSql = """
                (r.interrupted=1 or exists(select 1 from text_to_sql_run_step s
                  where s.run_id=r.id and json_unquote(json_extract(s.state_snapshot_json,'$.interrupted'))='true'))
                """;
        String filterSql = """
                from text_to_sql_run r
                left join text_to_sql_eval_question q on q.source_run_id=r.id
                where r.source_type=? and (? is null or r.original_question like ? or r.final_answer like ?)
                  and (? is null or r.conversation_id=?) and (? is null or r.business_id=?)
                  and (? is null or r.question_type=?) and (? is null or r.status=?)
                  and (? is null or r.sql_action=?) and (? is null or %s=?)
                  and (? is null or r.feedback_result=?)
                """.formatted(clarifiedSql);
        Object[] filterValues = {source, like, like, like, trim(conversationId), trim(conversationId),
                trim(businessId), trim(businessId), trim(questionType), trim(questionType),
                trim(status), trim(status), trim(sqlAction), trim(sqlAction), clarified, clarified,
                trim(feedbackResult), trim(feedbackResult)};
        Long total = jdbc.queryForObject("select count(*) " + filterSql, Long.class, filterValues);
        List<Map<String, Object>> rows = total == null || total == 0 ? List.of() : jdbc.query("""
                select r.*,
                       case when %s then 1 else 0 end ever_clarified,
                       q.id eval_sample_id
                """.formatted(clarifiedSql) + filterSql + """
                
                order by r.created_at desc,r.id desc limit ? offset ?
                """, (rs, rowNum) -> row(rs), concat(filterValues, size, (page - 1) * size));
        return new PageResult<>(page, size, total == null ? 0L : total, rows);
    }

    public Map<String, Object> detail(Long id) {
        Map<String, Object> result = new LinkedHashMap<>(jdbc.query("""
                select r.*,
                       case when r.interrupted=1 or exists(select 1 from text_to_sql_run_step s
                         where s.run_id=r.id and json_unquote(json_extract(s.state_snapshot_json,'$.interrupted'))='true')
                         then 1 else 0 end ever_clarified,
                       q.id eval_sample_id
                from text_to_sql_run r
                left join text_to_sql_eval_question q on q.source_run_id=r.id
                where r.id=?
                """, (rs, rowNum) -> row(rs), id)
                .stream().findFirst().orElseThrow(() -> invalid("运行记录不存在")));
        result.put("steps", jdbc.query("""
                select id,step_index stepIndex,node_name nodeName,source,lang_graph_step langGraphStep,
                       cast(next_nodes as char) nextNodes,cast(state_snapshot_json as char) stateSnapshot,
                       checkpoint_created_at checkpointCreatedAt,saved_at savedAt
                from text_to_sql_run_step where run_id=? order by step_index,id
                """, (rs, rowNum) -> mapRow(rs), id));
        result.put("feedbacks", jdbc.query("""
                select id,feedback_result feedbackResult,error_type errorType,comment,created_by createdBy,
                       created_at createdAt from text_to_sql_feedback where run_id=? order by id desc
                """, (rs, rowNum) -> mapRow(rs), id));
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long feedback(TextToSqlOperationsModels.FeedbackRequest request) {
        String result = request.feedbackResult().trim().toUpperCase(Locale.ROOT);
        if (!List.of("CORRECT", "INCORRECT").contains(result)) {
            throw invalid("反馈结果只能是CORRECT或INCORRECT");
        }
        if ("INCORRECT".equals(result) && !StringUtils.hasText(request.errorType())) {
            throw invalid("错误反馈必须选择错误类型");
        }
        Map<String, Object> run = byConversation(request.conversationId());
        Long runId = ((Number) run.get("id")).longValue();
        jdbc.update("""
                insert into text_to_sql_feedback(run_id,conversation_id,feedback_result,error_type,comment,
                                                 created_by,created_at)
                values(?,?,?,?,?,?,now())
                """, runId, request.conversationId(), result, trim(request.errorType()),
                trim(request.comment()), UserContext.getUserId());
        jdbc.update("""
                update text_to_sql_run set feedback_result=?,feedback_error_type=?,feedback_comment=?,
                    feedback_at=now(),updated_at=now() where id=?
                """, result, trim(request.errorType()), trim(request.comment()), runId);
        return jdbc.queryForObject("select max(id) from text_to_sql_feedback where run_id=?", Long.class, runId);
    }

    private void saveSteps(Long runId, String conversationId, List<Map<String, Object>> history) {
        jdbc.update("delete from text_to_sql_run_step where run_id=?", runId);
        if (history == null) return;
        for (Map<String, Object> step : history) {
            jdbc.update("""
                    insert into text_to_sql_run_step(run_id,conversation_id,step_index,node_name,source,
                        lang_graph_step,next_nodes,state_snapshot_json,checkpoint_created_at,saved_at)
                    values(?,?,?,?,?,?,?,?,?,now())
                    """, runId, conversationId, number(step.get("stepIndex")), step.get("nodeName"),
                    step.get("source"), number(step.get("langGraphStep")), write(step.get("nextNodes")),
                    write(step.get("stateSnapshot")), step.get("checkpointCreatedAt"));
        }
    }

    private Map<String, Object> row(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> result = mapRow(rs);
        for (String key : List.of("used_tables", "used_fields", "missing_info", "query_columns",
                "query_rows_sample", "analysis_json", "state_snapshot_json")) {
            if (result.containsKey(key) && result.get(key) instanceof String value) {
                result.put(key, read(value));
            }
        }
        return result;
    }

    private static Map<String, Object> mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        var metadata = rs.getMetaData();
        for (int i = 1; i <= metadata.getColumnCount(); i++) {
            row.put(metadata.getColumnLabel(i), rs.getObject(i));
        }
        return row;
    }

    private String analysisSummary(Map<String, Object> analysis) {
        return analysis == null ? null : String.valueOf(analysis.getOrDefault("summary", ""));
    }
    private Integer number(Object value) { return value instanceof Number n ? n.intValue() : null; }
    private String write(Object value) {
        if (value == null) return null;
        try { return json.writeValueAsString(value); }
        catch (Exception exception) { throw invalid("运行数据序列化失败"); }
    }
    private Object read(String value) {
        try { return json.readValue(value, JSON_OBJECT); }
        catch (Exception exception) { return value; }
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





