package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.models.mcp.datasource.ExternalDataSourceSqlExecutor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Groovy 动态工具 runSql 数据源白名单测试。
 *
 * @author lzh
 */
class ScriptRunSqlTest {

    /**
     * 校验动态工具可以查询自己绑定的数据源。
     */
    @Test
    void shouldQueryAllowedDataSource() {
        ExternalDataSourceSqlExecutor sqlExecutor = Mockito.mock(ExternalDataSourceSqlExecutor.class);
        Map<String, Object> expected = new LinkedHashMap<String, Object>();
        expected.put("row_count", 1);
        Mockito.when(sqlExecutor.query(Mockito.eq(1L), Mockito.anyString(),
                        Mockito.anyMap(), Mockito.eq(100)))
                .thenReturn(expected);

        List<Long> allowedDataSourceIdList = new ArrayList<Long>();
        allowedDataSourceIdList.add(1L);
        GroovyScriptExecuteServiceImpl.ScriptRunSql runSql =
                new GroovyScriptExecuteServiceImpl.ScriptRunSql(sqlExecutor, allowedDataSourceIdList);

        Map<String, Object> result = runSql.runSql(
                "select id from course where name = :name",
                buildParams("name", "MCP"));

        Assertions.assertEquals(expected, result);
        Mockito.verify(sqlExecutor).query(Mockito.eq(1L), Mockito.anyString(),
                Mockito.anyMap(), Mockito.eq(100));
    }

    /**
     * 校验动态工具不能查询白名单之外的数据源。
     */
    @Test
    void shouldRejectUnlinkedDataSource() {
        ExternalDataSourceSqlExecutor sqlExecutor = Mockito.mock(ExternalDataSourceSqlExecutor.class);
        List<Long> allowedDataSourceIdList = new ArrayList<Long>();
        allowedDataSourceIdList.add(1L);
        GroovyScriptExecuteServiceImpl.ScriptRunSql runSql =
                new GroovyScriptExecuteServiceImpl.ScriptRunSql(sqlExecutor, allowedDataSourceIdList);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> runSql.runSql(2L, "select 1"));
        Mockito.verifyNoInteractions(sqlExecutor);
    }

    /**
     * 校验绑定多个数据源时必须明确指定数据源 ID。
     */
    @Test
    void shouldRequireDataSourceIdWhenMultipleSourcesLinked() {
        ExternalDataSourceSqlExecutor sqlExecutor = Mockito.mock(ExternalDataSourceSqlExecutor.class);
        List<Long> allowedDataSourceIdList = new ArrayList<Long>();
        allowedDataSourceIdList.add(1L);
        allowedDataSourceIdList.add(2L);
        GroovyScriptExecuteServiceImpl.ScriptRunSql runSql =
                new GroovyScriptExecuteServiceImpl.ScriptRunSql(sqlExecutor, allowedDataSourceIdList);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> runSql.runSql("select 1"));
        Mockito.verifyNoInteractions(sqlExecutor);
    }

    /**
     * 构建单个 SQL 命名参数。
     *
     * @param key 参数名
     * @param value 参数值
     * @return 参数 Map
     */
    private Map<String, Object> buildParams(String key, Object value) {
        Map<String, Object> params = new LinkedHashMap<String, Object>();
        params.put(key, value);
        return params;
    }
}
