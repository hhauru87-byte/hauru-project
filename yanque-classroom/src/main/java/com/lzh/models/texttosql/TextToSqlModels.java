package com.lzh.models.texttosql;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.Map;

/** Text-to-SQL 跨层传输对象，统一使用前端和 Python 约定的驼峰字段。 */
public final class TextToSqlModels {
    private TextToSqlModels() {
    }

    /** Python 请求 Java 执行只读 SQL。 */
    public record ExecuteRequest(
            @NotBlank(message = "SQL不能为空") String sql,
            @NotEmpty(message = "使用表不能为空") List<String> usedTables) {
    }

    /** Java 实际执行后的结果；executedSql 可能包含 Java 补充的 LIMIT。 */
    public record ExecuteResponse(
            String executedSql,
            List<String> columns,
            List<Map<String, Object>> rows,
            int rowCount) {
    }

    /** 管理端提交的自然语言问题。 */
    public record RouteRequest(
            @NotBlank(message = "用户问题不能为空") String userQuestion,
            String conversationId) {
    }

    /** Python 返回的数据分析结果和 LangGraph 节点轨迹。 */
    public record RouteResponse(
            String conversationId,
            String questionType,
            String businessId,
            String businessName,
            String action,
            String finalAnswer,
            String sql,
            String executedSql,
            List<String> usedTables,
            List<String> usedFields,
            List<String> columns,
            List<Map<String, Object>> rows,
            Integer rowCount,
            Map<String, Object> analysis,
            Boolean interrupted,
            List<Map<String, Object>> stateHistory) {
    }
}
