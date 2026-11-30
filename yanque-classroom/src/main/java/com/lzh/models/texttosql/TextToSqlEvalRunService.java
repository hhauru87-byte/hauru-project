package com.lzh.models.texttosql;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.util.UserContext;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** 异步执行启用评测样本，并保存逐条结果与断言判定。 */
@Service
public class TextToSqlEvalRunService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final TextToSqlEvalQuestionService questionService;
    private final TextToSqlService textToSqlService;

    public TextToSqlEvalRunService(
            JdbcTemplate jdbc, ObjectMapper json,
            TextToSqlEvalQuestionService questionService, TextToSqlService textToSqlService) {
        this.jdbc = jdbc;
        this.json = json;
        this.questionService = questionService;
        this.textToSqlService = textToSqlService;
    }

    public Long create(TextToSqlOperationsModels.EvalRunRequest request) {
        List<Map<String, Object>> questions = questionService.activeByIds(request.evalQuestionIds());
        if (questions.size() != request.evalQuestionIds().stream().distinct().count()) {
            throw invalid("只能选择存在且状态为ACTIVE的评测样本");
        }
        Long userId = UserContext.getUserId();
        jdbc.update("""
                insert into text_to_sql_eval_run(name,status,sample_count,pass_count,fail_count,pass_rate,
                    scope_json,summary_json,started_at,created_by,created_at,updated_at)
                values(?,'RUNNING',?,0,0,0,?,'{}',now(),?,now(),now())
                """, request.name().trim(), questions.size(), write(Map.of("evalQuestionIds", request.evalQuestionIds())), userId);
        Long runId = jdbc.queryForObject("select max(id) from text_to_sql_eval_run", Long.class);
        CompletableFuture.runAsync(() -> execute(runId, questions, userId));
        return runId;
    }

    public PageResult<Map<String, Object>> page(int pageNum, int pageSize, String status) {
        int page = Math.max(pageNum, 1), size = Math.min(Math.max(pageSize, 1), 100);
        Long total = jdbc.queryForObject("""
                select count(*) from text_to_sql_eval_run where (? is null or status=?)
                """, Long.class, blank(status), blank(status));
        List<Map<String, Object>> rows = total == null || total == 0 ? List.of() : jdbc.query("""
                select * from text_to_sql_eval_run where (? is null or status=?)
                order by created_at desc,id desc limit ? offset ?
                """, (rs, rowNum) -> mapRow(rs), blank(status), blank(status), size, (page - 1) * size);
        return new PageResult<>(page, size, total == null ? 0L : total, rows);
    }

    public Map<String, Object> detail(Long id) {
        return jdbc.query("select * from text_to_sql_eval_run where id=?",
                (rs, rowNum) -> mapRow(rs), id).stream().findFirst()
                .orElseThrow(() -> invalid("评测任务不存在"));
    }

    public List<Map<String, Object>> results(Long runId) {
        detail(runId);
        List<Map<String, Object>> results = jdbc.query("""
                select * from text_to_sql_eval_run_result where eval_run_id=? order by id
                """, (rs, rowNum) -> mapRow(rs), runId);
        for (Map<String, Object> result : results) {
            Long resultId = ((Number) result.get("id")).longValue();
            result.put("assertions", jdbc.query("""
                    select * from text_to_sql_eval_run_assertion_result
                    where eval_run_result_id=? order by id
                    """, (rs, rowNum) -> mapRow(rs), resultId));
        }
        return results;
    }

    @Transactional(rollbackFor = Exception.class)
    public void clarify(Long resultId, TextToSqlOperationsModels.EvalClarifyRequest request) {
        Map<String, Object> old = jdbc.query("select * from text_to_sql_eval_run_result where id=?",
                (rs, rowNum) -> mapRow(rs), resultId).stream().findFirst()
                .orElseThrow(() -> invalid("评测结果不存在"));
        if (!"CLARIFICATION_REQUIRED".equals(old.get("failure_type"))) {
            throw invalid("只有等待澄清的评测结果可以继续");
        }
        Long evalRunId = number(old.get("eval_run_id"));
        Long questionId = number(old.get("eval_question_id"));
        String conversationId = String.valueOf(old.get("conversation_id"));
        jdbc.update("update text_to_sql_eval_run_result set failure_type='CLARIFICATION_RUNNING' where id=?", resultId);
        try {
            TextToSqlModels.RouteResponse response = textToSqlService.continueAnalysis(
                    new TextToSqlOperationsModels.ContinueRequest(conversationId, request.userAnswer()));
            jdbc.update("delete from text_to_sql_eval_run_assertion_result where eval_run_result_id=?", resultId);
            Evaluation evaluation = evaluate(evalRunId, resultId, questionId, response);
            updateResult(resultId, response, evaluation, null, 0L);
        } catch (RuntimeException exception) {
            jdbc.update("""
                    update text_to_sql_eval_run_result set passed=0,failure_type='RUN_ERROR',
                        failure_reason=?,execution_error=? where id=?
                    """, message(exception), message(exception), resultId);
        }
        summarize(evalRunId);
    }

    private void execute(Long evalRunId, List<Map<String, Object>> questions, Long userId) {
        try {
            for (Map<String, Object> question : questions) executeOne(evalRunId, question, userId);
            summarize(evalRunId);
        } catch (RuntimeException exception) {
            jdbc.update("""
                    update text_to_sql_eval_run set status='FAILED',error_message=?,finished_at=now(),updated_at=now()
                    where id=?
                    """, message(exception), evalRunId);
        }
    }

    private void executeOne(Long evalRunId, Map<String, Object> question, Long userId) {
        Long questionId = number(question.get("id"));
        String text = String.valueOf(question.get("question"));
        Instant started = Instant.now();
        Long resultId = insertRunningResult(evalRunId, questionId, text, question);
        try {
            TextToSqlModels.RouteResponse response = textToSqlService.analyzeForEvaluation(text, userId);
            Evaluation evaluation = evaluate(evalRunId, resultId, questionId, response);
            updateResult(resultId, response, evaluation, null,
                    Duration.between(started, Instant.now()).toMillis());
        } catch (RuntimeException exception) {
            jdbc.update("""
                    update text_to_sql_eval_run_result set passed=0,failure_type='RUN_ERROR',
                        failure_reason=?,execution_error=?,duration_ms=? where id=?
                    """, message(exception), message(exception),
                    Duration.between(started, Instant.now()).toMillis(), resultId);
        }
    }

    private Long insertRunningResult(
            Long evalRunId, Long questionId, String text, Map<String, Object> question) {
        jdbc.update("""
                insert into text_to_sql_eval_run_result(eval_run_id,eval_question_id,question,business_id,
                    eval_target,sample_category,passed,failure_type,created_at)
                values(?,?,?,?,?,?,0,'RUNNING',now())
                """, evalRunId, questionId, text, question.get("business_id"),
                question.get("eval_target"), question.get("sample_category"));
        return jdbc.queryForObject("""
                select max(id) from text_to_sql_eval_run_result where eval_run_id=? and eval_question_id=?
                """, Long.class, evalRunId, questionId);
    }

    private Evaluation evaluate(
            Long evalRunId, Long resultId, Long questionId, TextToSqlModels.RouteResponse response) {
        if (Boolean.TRUE.equals(response.interrupted())) {
            return new Evaluation(false, "CLARIFICATION_REQUIRED", "流程需要补充信息");
        }
        boolean passed = true;
        String firstFailureType = null, firstFailureReason = null;
        for (Map<String, Object> assertion : questionService.assertions(questionId)) {
            String key = String.valueOf(assertion.get("actual_key"));
            String operator = String.valueOf(assertion.get("operator"));
            String expected = assertion.get("expected_value") == null
                    ? null : String.valueOf(assertion.get("expected_value"));
            Object actual = actual(response, key);
            boolean assertionPassed = matches(actual, operator, expected);
            String failureType = assertionPassed ? null : String.valueOf(assertion.get("failure_type"));
            String reason = assertionPassed ? null
                    : key + " " + operator + " 期望 " + expected + "，实际 " + write(actual);
            jdbc.update("""
                    insert into text_to_sql_eval_run_assertion_result(eval_run_id,eval_run_result_id,
                        eval_question_id,eval_assertion_id,actual_key,operator,expected_value,actual_value_json,
                        required,passed,failure_type,failure_reason,score,created_at)
                    values(?,?,?,?,?,?,?,?,?,?,?,?,?,now())
                    """, evalRunId, resultId, questionId, assertion.get("id"), key, operator, expected,
                    write(actual), assertion.get("required"), assertionPassed, failureType, reason,
                    assertionPassed ? 100 : 0);
            boolean required = !Objects.equals(assertion.get("required"), false)
                    && !Objects.equals(assertion.get("required"), 0);
            if (!assertionPassed && required) {
                passed = false;
                if (firstFailureType == null) {
                    firstFailureType = failureType;
                    firstFailureReason = reason;
                }
            }
        }
        return new Evaluation(passed, firstFailureType, firstFailureReason);
    }

    private void updateResult(Long resultId, TextToSqlModels.RouteResponse response,
                              Evaluation evaluation, String error, long durationMs) {
        jdbc.update("""
                update text_to_sql_eval_run_result set conversation_id=?,passed=?,failure_type=?,failure_reason=?,
                    actual_state_json=?,actual_sql=?,actual_answer=?,execution_error=?,duration_ms=? where id=?
                """, response.conversationId(), evaluation.passed(), evaluation.failureType(),
                evaluation.reason(), write(response), response.executedSql(), response.finalAnswer(),
                error, durationMs, resultId);
    }

    private void summarize(Long evalRunId) {
        Integer count = jdbc.queryForObject(
                "select count(*) from text_to_sql_eval_run_result where eval_run_id=?", Integer.class, evalRunId);
        Integer pass = jdbc.queryForObject(
                "select count(*) from text_to_sql_eval_run_result where eval_run_id=? and passed=1", Integer.class, evalRunId);
        Integer waiting = jdbc.queryForObject("""
                select count(*) from text_to_sql_eval_run_result
                where eval_run_id=? and failure_type in ('CLARIFICATION_REQUIRED','CLARIFICATION_RUNNING')
                """, Integer.class, evalRunId);
        int total = count == null ? 0 : count, passed = pass == null ? 0 : pass;
        Map<String, Integer> summary = new LinkedHashMap<>();
        jdbc.query("""
                select failure_type,count(*) amount from text_to_sql_eval_run_result
                where eval_run_id=? and failure_type is not null group by failure_type
                """, rs -> { summary.put(rs.getString("failure_type"), rs.getInt("amount")); }, evalRunId);
        String status = waiting != null && waiting > 0 ? "WAITING_CLARIFICATION" : "COMPLETED";
        BigDecimal rate = total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(passed * 100.0 / total).setScale(2, java.math.RoundingMode.HALF_UP);
        jdbc.update("""
                update text_to_sql_eval_run set status=?,sample_count=?,pass_count=?,fail_count=?,pass_rate=?,
                    summary_json=?,finished_at=case when ?='COMPLETED' then now() else null end,updated_at=now()
                where id=?
                """, status, total, passed, total - passed, rate, write(summary), status, evalRunId);
    }

    private Object actual(TextToSqlModels.RouteResponse response, String key) {
        return switch (key) {
            case "business_id" -> response.businessId();
            case "business_name" -> response.businessName();
            case "question_type" -> response.questionType();
            case "action" -> response.action();
            case "used_tables" -> response.usedTables();
            case "used_fields" -> response.usedFields();
            case "interrupted" -> Boolean.TRUE.equals(response.interrupted());
            case "generated_sql", "sql" -> response.sql();
            case "executed_sql" -> response.executedSql();
            case "final_answer" -> response.finalAnswer();
            default -> response.analysis() == null ? null : response.analysis().get(key);
        };
    }

    private boolean matches(Object actual, String operator, String expected) {
        String normalizedOperator = operator.toUpperCase(Locale.ROOT);
        if (!List.of("IS_EMPTY", "IS_NOT_EMPTY").contains(normalizedOperator)
                && (expected == null || expected.isBlank())) {
            return false;
        }
        String actualText = actual instanceof List<?> list
                ? String.join(",", list.stream().map(String::valueOf).toList())
                : String.valueOf(actual);
        return switch (normalizedOperator) {
            case "EQ" -> actualText.equalsIgnoreCase(String.valueOf(expected));
            case "NE" -> !actualText.equalsIgnoreCase(String.valueOf(expected));
            case "CONTAINS" -> actualText.contains(String.valueOf(expected));
            case "NOT_CONTAINS" -> !actualText.contains(String.valueOf(expected));
            case "IS_EMPTY" -> actual == null || actualText.isBlank() || "[]".equals(actualText);
            case "IS_NOT_EMPTY" -> actual != null && !actualText.isBlank() && !"[]".equals(actualText);
            default -> false;
        };
    }

    private String write(Object value) {
        try { return json.writeValueAsString(value); }
        catch (Exception exception) { return String.valueOf(value); }
    }
    private static Map<String, Object> mapRow(ResultSet rs) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        var metadata = rs.getMetaData();
        for (int i = 1; i <= metadata.getColumnCount(); i++) row.put(metadata.getColumnLabel(i), rs.getObject(i));
        return row;
    }
    private static Long number(Object value) { return value instanceof Number n ? n.longValue() : null; }
    private static String blank(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static String message(RuntimeException exception) {
        return exception.getMessage() == null ? "未知错误" : exception.getMessage();
    }
    private static BusinessException invalid(String message) {
        return BusinessException.of(CommonCode.PARAM_ERROR, message);
    }
    private record Evaluation(boolean passed, String failureType, String reason) { }
}


