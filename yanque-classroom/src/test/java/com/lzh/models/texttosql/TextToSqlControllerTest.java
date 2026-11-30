package com.lzh.models.texttosql;

import com.lzh.comon.exception.GlobalExceptionHandler;
import com.lzh.models.aichat.AiChatPythonProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TextToSqlControllerTest {

    @Test
    void internalEndpointExecutesSafeSelect() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        doReturn(List.of(Map.of("total_amount", 1280.50)))
                .when(jdbc).query(
                        anyString(), any(PreparedStatementSetter.class), any(ResultSetExtractor.class));
        AiChatPythonProperties properties = new AiChatPythonProperties();
        properties.setInternalToken("internal-secret");
        TextToSqlInternalController controller = new TextToSqlInternalController(
                new TextToSqlQueryService(jdbc, properties));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(post("/internal/ai/text-to-sql/execute")
                        .header("X-Internal-Token", "internal-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sql":"select sum(order_amount) total_amount from order_payment where status='SUCCESS'","usedTables":["order_payment"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.rowCount").value(1))
                .andExpect(jsonPath("$.data.executedSql").value(
                        "select sum(order_amount) total_amount from order_payment where status='SUCCESS' limit 200"));
    }

    @Test
    void internalEndpointRejectsWriteSqlWithoutExecutingIt() throws Exception {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AiChatPythonProperties properties = new AiChatPythonProperties();
        properties.setInternalToken("internal-secret");
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new TextToSqlInternalController(
                        new TextToSqlQueryService(jdbc, properties)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(post("/internal/ai/text-to-sql/execute")
                        .header("X-Internal-Token", "internal-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sql":"delete from order_payment","usedTables":["order_payment"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.data").doesNotExist());
    }
}
