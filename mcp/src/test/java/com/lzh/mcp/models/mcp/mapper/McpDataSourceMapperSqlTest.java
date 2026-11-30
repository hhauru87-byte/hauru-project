package com.lzh.mcp.models.mcp.mapper;

import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

/**
 * 数据源公开摘要查询 SQL 测试。
 *
 * @author lzh
 */
class McpDataSourceMapperSqlTest {

    /**
     * 校验 MCP 数据源列表查询不会读取敏感连接字段。
     *
     * @throws Exception 反射读取方法异常
     */
    @Test
    void publishedQueryShouldNotReadConnectionSecrets() throws Exception {
        Method method = McpDataSourceMapper.class.getMethod("selectPublished");
        Select select = method.getAnnotation(Select.class);
        Assertions.assertNotNull(select);

        String sql = joinSql(select.value()).toLowerCase();
        Assertions.assertFalse(sql.contains("jdbc_url"));
        Assertions.assertFalse(sql.contains("username"));
        Assertions.assertFalse(sql.contains("password_encrypted"));
        Assertions.assertTrue(sql.contains("publish_status = 1"));
    }

    /**
     * 拼接 MyBatis 注解 SQL。
     *
     * @param sqlArray SQL 数组
     * @return 完整 SQL
     */
    private String joinSql(String[] sqlArray) {
        StringBuilder builder = new StringBuilder();
        for (String sql : sqlArray) {
            builder.append(sql);
        }
        return builder.toString();
    }
}
