package com.lzh.models.texttosql;

import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.AiChatPythonProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

class TextToSqlExpandedSafetyTest {
    private JdbcTemplate jdbc;
    private TextToSqlQueryService service;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        AiChatPythonProperties properties = new AiChatPythonProperties();
        properties.setInternalToken("internal-secret");
        service = new TextToSqlQueryService(jdbc, properties);
    }

    @Test
    void executesStudentAggregateFromFormalMetadataCatalog() {
        doReturn(List.of(Map.of("student_count", 14L))).when(jdbc).query(
                anyString(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class));

        TextToSqlModels.ExecuteResponse response = service.execute(
                "internal-secret",
                new TextToSqlModels.ExecuteRequest(
                        "select count(id) student_count from student", List.of("student")));

        assertEquals(1, response.rowCount());
        assertEquals("select count(id) student_count from student limit 200", response.executedSql());
    }

    @Test
    void rejectsPasswordsEvenWhenAiConfigurationTablesAreAllowed() {
        assertThrows(BusinessException.class, () -> service.execute(
                "internal-secret",
                new TextToSqlModels.ExecuteRequest(
                        "select password from prompt_template", List.of("prompt_template"))));
    }
}
