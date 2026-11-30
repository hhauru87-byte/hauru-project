package com.lzh.models.texttosql;

import com.lzh.comon.exception.BusinessException;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证运行记录的完整筛选 SQL 可以在真实开发库执行。 */
@SpringBootTest
class TextToSqlRunPageDataProbeTest {
    @Autowired
    private TextToSqlRunService runService;
    @Autowired
    private TextToSqlEvalQuestionService evalQuestionService;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void pageProvidesClarificationAndEvalSampleState() {
        PageResult<Map<String, Object>> page = runService.page(
                1, 10, null, null, null, null,
                null, null, null, null, "USER");
        PageResult<Map<String, Object>> clarified = runService.page(
                1, 10, null, null, null, null,
                null, null, true, null, "USER");
        PageResult<Map<String, Object>> neverClarified = runService.page(
                1, 10, null, null, null, null,
                null, null, false, null, "USER");

        assertNotNull(page);
        assertNotNull(clarified);
        assertNotNull(neverClarified);
        if (!page.getList().isEmpty()) {
            Map<String, Object> first = page.getList().get(0);
            assertTrue(first.containsKey("ever_clarified"));
            assertTrue(first.containsKey("eval_sample_id"));
        }
    }

    @Test
    @Transactional
    void joiningSampleIsReflectedInTheRunRow() {
        String conversationId = "run-page-probe-" + UUID.randomUUID();
        jdbc.update("""
                insert into text_to_sql_run(conversation_id,source_type,original_question,final_question,
                    question_type,business_id,business_name,status,interrupted,sql_action,used_tables,
                    final_answer,created_at,updated_at)
                values(?,'USER','学生的作业情况','学生的作业情况','query','homework','作业',
                    'COMPLETED',0,'generate_sql',json_array('homework','homework_submission'),
                    '作业情况分析完成',now(),now())
                """, conversationId);
        Long runId = jdbc.queryForObject(
                "select id from text_to_sql_run where conversation_id=?", Long.class, conversationId);

        Long sampleId = evalQuestionService.createFromRun(runId);
        PageResult<Map<String, Object>> page = runService.page(
                1, 10, null, conversationId, "homework", "query",
                "COMPLETED", "generate_sql", false, null, "USER");

        assertEquals(1, page.getList().size());
        assertEquals(sampleId.longValue(), ((Number) page.getList().get(0).get("eval_sample_id")).longValue());
        assertEquals(sampleId.longValue(), ((Number) runService.detail(runId).get("eval_sample_id")).longValue());
        Map<String, Object> sample = evalQuestionService.detail(sampleId);
        assertEquals("CANDIDATE", sample.get("status"));
        assertEquals("NORMAL", sample.get("sample_category"));
        assertEquals("RUN_HISTORY", sample.get("source_type"));
    }

    @Test
    @Transactional
    void blankEvalQuestionFiltersMeanNoFilter() {
        String question = "blank-filter-probe-" + UUID.randomUUID();
        jdbc.update("""
                insert into text_to_sql_eval_question(question,business_id,business_name,eval_target,
                    sample_category,source_type,status,created_at,updated_at)
                values(?,'order','订单支付','END_TO_END','REGRESSION','MANUAL','ACTIVE',now(),now())
                """, question);

        PageResult<Map<String, Object>> page = evalQuestionService.page(
                1, 100, "", null, "", null, null, "");

        assertTrue(page.getList().stream().anyMatch(row -> question.equals(row.get("question"))),
                "空字符串筛选条件不应过滤掉评测样本");
    }

    @Test
    @Transactional
    void failedRunWithIncorrectFeedbackBecomesRegressionCandidate() {
        String conversationId = "failed-run-probe-" + UUID.randomUUID();
        jdbc.update("""
                insert into text_to_sql_run(conversation_id,source_type,original_question,final_question,
                    question_type,status,interrupted,feedback_result,feedback_error_type,feedback_comment,
                    created_at,updated_at)
                values(?,'USER','无法完成的问题','无法完成的问题','query','FAILED',0,
                    'INCORRECT','SQL_GENERATION_ERROR','历史错误需要持续回归',now(),now())
                """, conversationId);
        Long runId = jdbc.queryForObject(
                "select id from text_to_sql_run where conversation_id=?", Long.class, conversationId);

        Long sampleId = evalQuestionService.createFromRun(runId);
        Map<String, Object> sample = evalQuestionService.detail(sampleId);

        assertEquals("CANDIDATE", sample.get("status"));
        assertEquals("REGRESSION", sample.get("sample_category"));
        assertEquals("FEEDBACK", sample.get("source_type"));
    }

    @Test
    @Transactional
    void valueComparisonsRequireAnExpectedValue() {
        TextToSqlOperationsModels.EvalAssertionRequest assertion =
                new TextToSqlOperationsModels.EvalAssertionRequest(
                        "sql", "CONTAINS", " ", true, BigDecimal.ONE,
                        "SQL_GENERATION_ERROR", null, null, null, null, 1, null);
        TextToSqlOperationsModels.EvalQuestionRequest request =
                new TextToSqlOperationsModels.EvalQuestionRequest(
                        "断言空期望值校验", "order", "订单支付", "SQL_GENERATION",
                        "REGRESSION", null, null, "CANDIDATE", List.of(assertion));

        BusinessException error = assertThrows(BusinessException.class,
                () -> evalQuestionService.create(request));

        assertEquals("当前判断方式必须填写期望内容", error.getMessage());
    }
    @Test
    @Transactional
    void emptyChecksDoNotRequireAnExpectedValue() {
        TextToSqlOperationsModels.EvalAssertionRequest assertion =
                new TextToSqlOperationsModels.EvalAssertionRequest(
                        "final_answer", "IS_NOT_EMPTY", null, true, BigDecimal.ONE,
                        "ANALYSIS_ERROR", null, null, null, null, 1, null);
        TextToSqlOperationsModels.EvalQuestionRequest request =
                new TextToSqlOperationsModels.EvalQuestionRequest(
                        "回答不能为空校验", "order", "订单支付", "ANALYSIS",
                        "NORMAL", null, null, "CANDIDATE", List.of(assertion));

        Long sampleId = evalQuestionService.create(request);

        assertNotNull(sampleId);
    }}










