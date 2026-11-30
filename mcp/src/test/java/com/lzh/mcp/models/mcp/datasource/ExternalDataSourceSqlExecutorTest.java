package com.lzh.mcp.models.mcp.datasource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 外部数据源只读 SQL 安全规则测试。
 *
 * @author lzh
 */
class ExternalDataSourceSqlExecutorTest {

    private final ExternalDataSourceSqlExecutor sqlExecutor = new ExternalDataSourceSqlExecutor();

    /**
     * 校验普通 SELECT 和字符串中的业务文本可以通过安全检查。
     */
    @Test
    void shouldAllowReadonlySelect() {
        Assertions.assertDoesNotThrow(() -> sqlExecutor.validateReadonlySql(
                "select id, name, 'delete' as action_name from course where id = :id limit 10"));
    }

    /**
     * 校验写操作和多语句会被拒绝。
     */
    @Test
    void shouldRejectWriteAndMultipleStatements() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> sqlExecutor.validateReadonlySql("delete from course"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> sqlExecutor.validateReadonlySql("select * from course; drop table course"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> sqlExecutor.validateReadonlySql("select * from course for update"));
    }

    /**
     * 校验高风险查询函数和文件输出语法会被拒绝。
     */
    @Test
    void shouldRejectHighRiskSelect() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> sqlExecutor.validateReadonlySql("select sleep(10)"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> sqlExecutor.validateReadonlySql("select * from course into outfile '/tmp/course.txt'"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> sqlExecutor.validateReadonlySql("select * from course -- comment"));
    }
}
