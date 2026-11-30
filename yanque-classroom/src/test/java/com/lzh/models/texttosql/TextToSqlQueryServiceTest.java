package com.lzh.models.texttosql;

import com.lzh.comon.exception.BusinessException;
import com.lzh.models.aichat.AiChatPythonProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TextToSqlQueryServiceTest {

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
    void executesWhitelistedSelectAddsLimitAndAppliesQueryTimeout() throws Exception {
        PreparedStatement statement = mock(PreparedStatement.class);
        doAnswer(invocation -> {
            PreparedStatementSetter setter = invocation.getArgument(1);
            setter.setValues(statement);
            return List.of(Map.of("total_amount", 1280.50));
        }).when(jdbc).query(
                anyString(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class));

        TextToSqlModels.ExecuteResponse result = service.execute(
                "internal-secret",
                new TextToSqlModels.ExecuteRequest(
                        "select sum(order_amount) total_amount from order_payment where status='SUCCESS'",
                        List.of("order_payment")));

        assertEquals(1, result.rowCount());
        assertEquals(List.of("total_amount"), result.columns());
        assertEquals("select sum(order_amount) total_amount from order_payment where status='SUCCESS' limit 200",
                result.executedSql());
        verify(statement).setQueryTimeout(10);
        verify(jdbc).query(
                anyString(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class));
    }

    @Test
    void rejectsWriteStatement() {
        assertThrows(BusinessException.class, () -> service.execute(
                "internal-secret",
                new TextToSqlModels.ExecuteRequest("delete from order_payment", List.of("order_payment"))));
    }

    @Test
    void rejectsSensitiveField() {
        assertThrows(BusinessException.class, () -> service.execute(
                "internal-secret",
                new TextToSqlModels.ExecuteRequest(
                        "select student_phone from order_payment", List.of("order_payment"))));
    }

    @Test
    void rejectsTableOutsideDeclaredWhitelist() {
        assertThrows(BusinessException.class, () -> service.execute(
                "internal-secret",
                new TextToSqlModels.ExecuteRequest("select id from sys_user", List.of("sys_user"))));
    }
}
