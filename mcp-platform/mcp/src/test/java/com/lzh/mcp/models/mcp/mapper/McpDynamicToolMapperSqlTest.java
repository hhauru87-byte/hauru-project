package com.lzh.mcp.models.mcp.mapper;

import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

/**
 * 动态工具 Mapper SQL 回归测试。
 *
 * @author lzh
 */
class McpDynamicToolMapperSqlTest {

    /**
     * 校验 Day02 使用的动态工具基础查询不能依赖 Day03 扩展字段。
     *
     * @throws Exception 反射读取方法异常
     */
    @Test
    void day02BasicSqlShouldNotUseDay03Columns() throws Exception {
        assertNoDay03Column("selectBasicAll");
        assertNoDay03Column("selectBasicEnabledList");
        assertNoDay03Column("selectBasicEnabledByToolName", String.class);
        assertNoDay03Column("countEnabled");
    }

    /**
     * 断言指定 Mapper 方法的查询 SQL 不包含 Day03 扩展字段。
     *
     * @param methodName     方法名称
     * @param parameterTypes 方法参数类型
     * @throws Exception 反射读取方法异常
     */
    private void assertNoDay03Column(String methodName, Class<?>... parameterTypes) throws Exception {
        Method method = McpDynamicToolMapper.class.getMethod(methodName, parameterTypes);
        Select select = method.getAnnotation(Select.class);
        Assertions.assertNotNull(select, methodName + " 必须使用 @Select 标明查询 SQL");

        String sql = joinSql(select.value());
        Assertions.assertFalse(sql.contains("publish_status"), methodName + " 不能依赖 Day03 发布状态字段");
        Assertions.assertFalse(sql.contains("groovy_script"), methodName + " 不能依赖 Day03 脚本字段");
        Assertions.assertFalse(sql.contains("linked_request_keys"), methodName + " 不能依赖 Day03 API 白名单字段");
        Assertions.assertFalse(sql.contains("linked_data_source_ids"), methodName + " 不能依赖 Day03 数据源白名单字段");
    }

    /**
     * 拼接 MyBatis 注解中的 SQL 数组。
     *
     * @param sqlArray SQL 数组
     * @return 拼接后的 SQL 文本
     */
    private String joinSql(String[] sqlArray) {
        StringBuilder builder = new StringBuilder();
        for (String sql : sqlArray) {
            builder.append(sql);
        }
        return builder.toString();
    }
}
