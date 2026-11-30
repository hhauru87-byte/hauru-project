package com.lzh.models.texttosql;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.AiChatPythonProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text-to-SQL 只读查询模块。
 *
 * <p>大模型生成的 SQL 永远视为不可信输入。本模块在数据库调用前独立完成令牌、语句类型、
 * 表白名单、敏感字段、返回行数和执行时间校验，Python 无法绕过这些规则。</p>
 */
@Service
public class TextToSqlQueryService {
    private static final int MAX_SQL_LENGTH = 10_000;
    private static final int MAX_ROWS = 200;
    private static final int QUERY_TIMEOUT_SECONDS = 10;
    private static final Set<String> ALLOWED_TABLES = Set.of(
            "order_payment", "order_refund", "prepay_order", "order_product",
            "student", "student_product", "sys_course", "sys_course_detail",
            "sys_class", "sys_campus", "sys_class_schedule", "sys_class_duty",
            "student_sop", "student_learning_plan", "student_learning_calendar",
            "student_followup_tag", "student_followup_record", "homework",
            "homework_submission", "course_homework_template", "exam_question",
            "exam_question_option", "exam_question_course", "exam_paper",
            "exam_paper_question", "exam", "student_exam_record", "student_exam_answer",
            "ai_chat_session", "ai_chat_message", "knowledge_base", "knowledge_document",
            "prompt_template", "prompt_template_version");
    private static final Set<String> BLOCKED_FIELDS = Set.of(
            "student_name", "student_phone", "unique_order_no", "unique_refund_no",
            "fail_reason", "review_remark", "password", "manager_phone", "phone",
            "union_id", "message_content", "answer_content");
    private static final Pattern TABLE_PATTERN = Pattern.compile(
            "(?i)\\b(?:from|join)\\s+`?([a-zA-Z][a-zA-Z0-9_]*)`?");
    private static final Pattern LIMIT_PATTERN = Pattern.compile("(?i)\\blimit\\s+(\\d+)\\s*$");
    private static final Pattern FORBIDDEN_KEYWORDS = Pattern.compile(
            "(?i)\\b(insert|update|delete|drop|alter|truncate|create|replace|grant|revoke|call|execute|union|outfile|dumpfile|load_file|sleep|benchmark)\\b");

    private final JdbcTemplate jdbc;
    private final AiChatPythonProperties properties;

    public TextToSqlQueryService(JdbcTemplate jdbc, AiChatPythonProperties properties) {
        this.jdbc = jdbc;
        this.properties = properties;
    }

    /** 校验并执行一条正式业务目录内的 SELECT，最多返回 200 行。 */
    public TextToSqlModels.ExecuteResponse execute(
            String internalToken,
            TextToSqlModels.ExecuteRequest request) {
        verifyInternalToken(internalToken);
        String executedSql = validateAndLimit(request.sql(), request.usedTables());
        List<Map<String, Object>> rows = queryWithTimeout(executedSql);
        List<String> columns = rows.isEmpty() ? List.of() : List.copyOf(rows.get(0).keySet());
        return new TextToSqlModels.ExecuteResponse(executedSql, columns, rows, rows.size());
    }

    /** 为每条模型查询单独设置超时，避免慢 SQL 长时间占用数据库连接。 */
    private List<Map<String, Object>> queryWithTimeout(String sql) {
        PreparedStatementSetter timeoutSetter = statement ->
                statement.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
        ResultSetExtractor<List<Map<String, Object>>> extractor = resultSet -> {
            List<Map<String, Object>> rows = new ArrayList<>();
            ResultSetMetaData metadata = resultSet.getMetaData();
            int columnCount = metadata.getColumnCount();
            while (resultSet.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
                    row.put(metadata.getColumnLabel(columnIndex), resultSet.getObject(columnIndex));
                }
                rows.add(row);
            }
            return rows;
        };
        return jdbc.query(sql, timeoutSetter, extractor);
    }

    private String validateAndLimit(String rawSql, List<String> declaredTables) {
        if (!StringUtils.hasText(rawSql) || rawSql.length() > MAX_SQL_LENGTH) {
            throw invalid("SQL为空或长度超过限制");
        }
        String sql = rawSql.trim();
        String lower = sql.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("select ")) throw invalid("只允许执行SELECT查询");
        if (sql.contains(";") || sql.contains("--") || sql.contains("#")
                || sql.contains("/*") || sql.contains("*/")) {
            throw invalid("SQL不能包含多语句或注释");
        }
        if (FORBIDDEN_KEYWORDS.matcher(sql).find()) throw invalid("SQL包含禁止的关键字或函数");
        if (Pattern.compile("(?i)\\bselect\\s+(?:[a-zA-Z][a-zA-Z0-9_]*\\.)?\\*").matcher(sql).find()) {
            throw invalid("禁止使用SELECT *，必须明确列出字段");
        }
        for (String blockedField : BLOCKED_FIELDS) {
            if (Pattern.compile("(?i)(?<![a-zA-Z0-9_])" + Pattern.quote(blockedField)
                    + "(?![a-zA-Z0-9_])").matcher(sql).find()) {
                throw invalid("SQL包含禁止查询的敏感字段：" + blockedField);
            }
        }

        Set<String> actualTables = new LinkedHashSet<>();
        Matcher tableMatcher = TABLE_PATTERN.matcher(sql);
        while (tableMatcher.find()) actualTables.add(tableMatcher.group(1).toLowerCase(Locale.ROOT));
        if (actualTables.isEmpty() || !ALLOWED_TABLES.containsAll(actualTables)) {
            throw invalid("SQL使用了非正式目录白名单表");
        }
        Set<String> normalizedDeclaredTables = new LinkedHashSet<>();
        if (declaredTables != null) {
            for (String table : declaredTables) {
                if (StringUtils.hasText(table)) normalizedDeclaredTables.add(table.toLowerCase(Locale.ROOT));
            }
        }
        if (!actualTables.equals(normalizedDeclaredTables)) {
            throw invalid("SQL实际使用表与模型声明不一致");
        }

        Matcher limitMatcher = LIMIT_PATTERN.matcher(sql);
        if (!limitMatcher.find()) return sql + " limit " + MAX_ROWS;
        int requestedLimit;
        try { requestedLimit = Integer.parseInt(limitMatcher.group(1)); }
        catch (NumberFormatException exception) { throw invalid("LIMIT参数不合法"); }
        if (requestedLimit < 1) throw invalid("LIMIT必须大于0");
        return requestedLimit <= MAX_ROWS
                ? sql : sql.substring(0, limitMatcher.start()) + "limit " + MAX_ROWS;
    }

    private void verifyInternalToken(String actualToken) {
        String expectedToken = properties.getInternalToken();
        if (!StringUtils.hasText(expectedToken) || !StringUtils.hasText(actualToken)
                || !MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                actualToken.getBytes(StandardCharsets.UTF_8))) {
            throw BusinessException.of(CommonCode.FORBIDDEN, "内部查询凭证无效");
        }
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(CommonCode.PARAM_ERROR, message);
    }
}
