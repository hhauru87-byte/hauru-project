package com.lzh.models.texttosql;

import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 注册 Text-to-SQL 菜单、接口权限与评测字典。 */
@Component
public class TextToSqlModuleInitializer {
    public static final String DEFAULT_EVAL_METADATA = """
            {
              "evalTargets":["ROUTING","TABLE_SELECTION","SQL_GENERATION","EXECUTION","ANALYSIS","END_TO_END"],
              "sampleCategories":["NORMAL","EDGE","REGRESSION"],
              "sourceTypes":["MANUAL","RUN_HISTORY","FEEDBACK"],
              "statuses":["CANDIDATE","ACTIVE","DISABLED"],
              "operators":["EQ","NE","CONTAINS","NOT_CONTAINS","IS_EMPTY","IS_NOT_EMPTY"],
              "failureTypes":["ROUTING_ERROR","TABLE_SELECTION_ERROR","FIELD_SELECTION_ERROR",
                "SQL_ACTION_ERROR","SQL_GENERATION_ERROR","EXECUTION_ERROR","ANALYSIS_ERROR",
                "CLARIFICATION_REQUIRED","CLARIFICATION_ERROR","RUN_ERROR"]
            }
            """;

    public static final Map<String, String> DEFAULT_EVAL_DICTIONARIES = Map.of(
            "evalTargets", "[\"ROUTING\",\"TABLE_SELECTION\",\"SQL_GENERATION\",\"EXECUTION\",\"ANALYSIS\",\"END_TO_END\"]",
            "sampleCategories", "[\"NORMAL\",\"EDGE\",\"REGRESSION\"]",
            "sourceTypes", "[\"MANUAL\",\"RUN_HISTORY\",\"FEEDBACK\"]",
            "statuses", "[\"CANDIDATE\",\"ACTIVE\",\"DISABLED\"]",
            "operators", "[\"EQ\",\"NE\",\"CONTAINS\",\"NOT_CONTAINS\",\"IS_EMPTY\",\"IS_NOT_EMPTY\"]",
            "failureTypes", "[\"ROUTING_ERROR\",\"TABLE_SELECTION_ERROR\",\"FIELD_SELECTION_ERROR\",\"SQL_ACTION_ERROR\",\"SQL_GENERATION_ERROR\",\"EXECUTION_ERROR\",\"ANALYSIS_ERROR\",\"CLARIFICATION_REQUIRED\",\"CLARIFICATION_ERROR\",\"RUN_ERROR\"]");
    private final JdbcTemplate jdbc;

    public TextToSqlModuleInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostConstruct
    public void initialize() {
        upsertPermission(0L, "text-to-sql", "Text-to-SQL", "MENU", null, 55);
        Long rootId = permissionId("text-to-sql");

        upsertPermission(rootId, "text-to-sql:analysis", "数据分析", "MENU", null, 1);
        upsertPermission(rootId, "text-to-sql:runs", "运行记录", "MENU", null, 2);
        upsertPermission(rootId, "text-to-sql:eval-questions", "评测样本", "MENU", null, 3);
        upsertPermission(rootId, "text-to-sql:eval-runs", "评测任务", "MENU", null, 4);

        Long analysisId = permissionId("text-to-sql:analysis");
        Long runsId = permissionId("text-to-sql:runs");
        Long questionsId = permissionId("text-to-sql:eval-questions");
        Long evalRunsId = permissionId("text-to-sql:eval-runs");
        upsertPermission(analysisId, "text-to-sql:analysis:route", "执行数据分析", "API",
                "POST /api/textToSql/route", 1);
        upsertPermission(analysisId, "text-to-sql:analysis:continue", "继续数据分析", "API",
                "POST /api/textToSql/continue", 2);
        upsertPermission(analysisId, "text-to-sql:analysis:feedback", "提交人工反馈", "API",
                "POST /api/textToSql/feedback", 3);
        upsertPermission(runsId, "text-to-sql:runs:read", "查看运行记录", "API",
                "GET /api/textToSql/runs", 1);
        upsertPermission(questionsId, "text-to-sql:eval-questions:read", "查看评测样本", "API",
                "GET /api/textToSql/evalQuestions", 1);
        upsertPermission(questionsId, "text-to-sql:eval-questions:write", "维护评测样本", "API",
                "POST|PUT /api/textToSql/evalQuestions", 2);
        upsertPermission(evalRunsId, "text-to-sql:eval-runs:read", "查看评测任务", "API",
                "GET /api/textToSql/evalRuns", 1);
        upsertPermission(evalRunsId, "text-to-sql:eval-runs:execute", "执行评测任务", "API",
                "POST /api/textToSql/evalRuns", 2);

        DEFAULT_EVAL_DICTIONARIES.forEach((name, value) -> jdbc.update("""
                insert into sys_config(k,v)
                select ?,? where not exists(select 1 from sys_config where k=?)
                """, TextToSqlEvalQuestionService.METADATA_PREFIX + name, value,
                TextToSqlEvalQuestionService.METADATA_PREFIX + name));
    }

    private void upsertPermission(
            Long parentId, String code, String name, String type, String path, int sort) {
        jdbc.update("""
                insert into sys_permission(parent_id,permission_code,permission_name,permission_type,api_path,
                                           sort_num,description,status,created_at,updated_at)
                select ?,?,?,?,?,?,'Text-to-SQL模块自动初始化','ENABLED',now(),now()
                where not exists(select 1 from sys_permission where permission_code=?)
                """, parentId, code, name, type, path, sort, code);
    }

    private Long permissionId(String code) {
        return jdbc.queryForObject(
                "select id from sys_permission where permission_code=?", Long.class, code);
    }
}

