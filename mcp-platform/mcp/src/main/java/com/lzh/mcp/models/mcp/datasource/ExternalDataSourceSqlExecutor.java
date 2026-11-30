package com.lzh.mcp.models.mcp.datasource;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 外部数据源只读 SQL 执行器。
 *
 * @author lzh
 */
@Component
public class ExternalDataSourceSqlExecutor {

    private static final int MAX_SQL_LENGTH = 5000;
    private static final int DEFAULT_QUERY_ROWS = 100;
    private static final int MAX_QUERY_ROWS = 500;
    private static final int QUERY_TIMEOUT_SECONDS = 30;

    private static final String[] FORBIDDEN_KEYWORDS = {
            "insert", "update", "delete", "drop", "alter", "truncate", "create",
            "replace", "merge", "grant", "revoke", "call", "execute", "outfile",
            "dumpfile", "load_file", "sleep", "benchmark", "lock"
    };

    @Autowired
    private ExternalDataSourcePoolManager poolManager;

    /**
     * 在指定数据源上执行无命名参数的只读查询。
     *
     * @param dataSourceId 数据源 ID
     * @param sql SELECT SQL
     * @param limit 最大返回行数
     * @return 结构化查询结果
     */
    public Map<String, Object> query(Long dataSourceId, String sql, Integer limit) {
        return query(dataSourceId, sql, new LinkedHashMap<String, Object>(), limit);
    }

    /**
     * 在指定数据源上执行带命名参数的只读查询。
     *
     * SQL 中可以使用 `:参数名` 占位符，参数值通过 PreparedStatement 绑定，避免字符串拼接。
     *
     * @param dataSourceId 数据源 ID
     * @param sql SELECT SQL
     * @param params SQL 命名参数
     * @param limit 最大返回行数
     * @return 结构化查询结果
     */
    public Map<String, Object> query(Long dataSourceId, String sql,
                                     Map<String, Object> params, Integer limit) {
        // 1、校验数据源、SQL 和返回行数。
        if (dataSourceId == null) {
            throw new IllegalArgumentException("dataSourceId 不能为空");
        }
        // 完成对SQL语句的安全性校验
        validateReadonlySql(sql);
        int maxRows = normalizeLimit(limit);

        // 2、把 :参数名 转换成 JDBC 问号占位符，并记录参数顺序。
        // 把SQL语句和参数信息封装到一个对象中
        NamedSql namedSql = parseNamedSql(sql.trim(), params);

        // 3、从已发布数据源连接池获取连接，以只读方式执行查询。
        // 我们现在要自己去执行SQL语句 你就要自己创建SQL的连接
        // dataSource 连接池的信息
        HikariDataSource dataSource = poolManager.getPool(dataSourceId);
        // dataSource.getConnection() 从连接池中获取一个数据库的连接
        // 如果不使用连接池 我们也可以使用传统的 JDBC 进行连接
        try (Connection connection = dataSource.getConnection()) {
            // 设置该连接为只读连接
            connection.setReadOnly(true);
            // prepareStatement 这个Statement是可以防止SQL注入
            try (PreparedStatement statement = connection.prepareStatement(namedSql.getJdbcSql())) {
                statement.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
                statement.setMaxRows(maxRows + 1);
                // 把外面传递过来的参数 跟 prepareStatement 中的占位符进行参数的替换
                bindParameters(statement, namedSql.getParameterValueList());
                // statement.executeQuery() 执行SQL语句
                try (ResultSet resultSet = statement.executeQuery()) {
                    return buildQueryResult(dataSourceId, resultSet, maxRows);
                }
            }
        } catch (Exception exception) {
            throw new IllegalStateException("只读 SQL 查询失败: " + exception.getMessage(), exception);
        }
    }

    /**
     * 校验 SQL 是否符合课堂项目的只读规则。
     *
     * @param sql SQL 文本
     */
    public void validateReadonlySql(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new IllegalArgumentException("SQL 不能为空");
        }

        String trimmedSql = sql.trim();
        String lowerSql = trimmedSql.toLowerCase(Locale.ROOT);
        if (trimmedSql.length() > MAX_SQL_LENGTH) {
            throw new IllegalArgumentException("SQL 过长，最大允许 " + MAX_SQL_LENGTH + " 个字符");
        }
        if (!lowerSql.matches("^select\\b[\\s\\S]*")) {
            throw new IllegalArgumentException("只允许执行 SELECT 查询");
        }
        if (trimmedSql.indexOf(';') >= 0) {
            throw new IllegalArgumentException("只允许执行单条 SELECT SQL，不允许包含分号");
        }
        if (lowerSql.contains("--") || lowerSql.contains("#")
                || lowerSql.contains("/*") || lowerSql.contains("*/")) {
            throw new IllegalArgumentException("SQL 不允许包含注释");
        }

        String sqlWithoutString = removeStringContent(lowerSql);
        for (String keyword : FORBIDDEN_KEYWORDS) {
            if (containsKeyword(sqlWithoutString, keyword)) {
                throw new IllegalArgumentException("SQL 包含禁止使用的关键字: " + keyword);
            }
        }
        if (sqlWithoutString.matches("[\\s\\S]*\\bfor\\s+update\\b[\\s\\S]*")) {
            throw new IllegalArgumentException("只读查询不允许使用 FOR UPDATE");
        }
    }

    /**
     * 规范化查询返回行数。
     *
     * @param limit 客户端传入的行数
     * @return 最终行数上限
     */
    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_QUERY_ROWS;
        }
        if (limit <= 0) {
            throw new IllegalArgumentException("limit 必须大于 0");
        }
        return Math.min(limit, MAX_QUERY_ROWS);
    }

    /**
     * 把命名参数 SQL 转换成 JDBC SQL。
     *
     * @param sql 原始 SQL
     * @param params 命名参数 Map
     * @return JDBC SQL 和有序参数
     */
    private NamedSql parseNamedSql(String sql, Map<String, Object> params) {
        Map<String, Object> safeParams = params == null
                ? new LinkedHashMap<String, Object>() : params;
        StringBuilder jdbcSql = new StringBuilder();
        List<Object> parameterValueList = new ArrayList<Object>();
        boolean singleQuoted = false;
        boolean doubleQuoted = false;
        boolean backtickQuoted = false;

        for (int index = 0; index < sql.length(); index++) {
            char current = sql.charAt(index);
            if (current == '\'' && !doubleQuoted && !backtickQuoted && !isEscaped(sql, index)) {
                singleQuoted = !singleQuoted;
                jdbcSql.append(current);
                continue;
            }
            if (current == '"' && !singleQuoted && !backtickQuoted && !isEscaped(sql, index)) {
                doubleQuoted = !doubleQuoted;
                jdbcSql.append(current);
                continue;
            }
            if (current == '`' && !singleQuoted && !doubleQuoted) {
                backtickQuoted = !backtickQuoted;
                jdbcSql.append(current);
                continue;
            }

            if (current == ':' && !singleQuoted && !doubleQuoted && !backtickQuoted
                    && index + 1 < sql.length() && isParameterStart(sql.charAt(index + 1))) {
                int endIndex = index + 2;
                while (endIndex < sql.length() && isParameterPart(sql.charAt(endIndex))) {
                    endIndex++;
                }
                String parameterName = sql.substring(index + 1, endIndex);
                if (!safeParams.containsKey(parameterName)) {
                    throw new IllegalArgumentException("缺少 SQL 参数: " + parameterName);
                }
                jdbcSql.append('?');
                parameterValueList.add(safeParams.get(parameterName));
                index = endIndex - 1;
                continue;
            }
            jdbcSql.append(current);
        }
        return new NamedSql(jdbcSql.toString(), parameterValueList);
    }

    /**
     * 判断当前字符是否被反斜杠转义。
     *
     * @param value 原始文本
     * @param index 字符位置
     * @return 是否被转义
     */
    private boolean isEscaped(String value, int index) {
        int slashCount = 0;
        for (int currentIndex = index - 1; currentIndex >= 0
                && value.charAt(currentIndex) == '\\'; currentIndex--) {
            slashCount++;
        }
        return slashCount % 2 == 1;
    }

    /**
     * 判断字符是否可以作为命名参数首字符。
     *
     * @param value 字符
     * @return 是否可以作为首字符
     */
    private boolean isParameterStart(char value) {
        return Character.isLetter(value) || value == '_';
    }

    /**
     * 判断字符是否可以出现在命名参数中。
     *
     * @param value 字符
     * @return 是否可以作为参数字符
     */
    private boolean isParameterPart(char value) {
        return Character.isLetterOrDigit(value) || value == '_';
    }

    /**
     * 按顺序绑定 SQL 参数。
     *
     * @param statement JDBC PreparedStatement
     * @param parameterValueList 参数值列表
     * @throws Exception JDBC 参数绑定异常
     */
    private void bindParameters(PreparedStatement statement, List<Object> parameterValueList) throws Exception {
        for (int index = 0; index < parameterValueList.size(); index++) {
            statement.setObject(index + 1, parameterValueList.get(index));
        }
    }

    /**
     * 读取 ResultSet 并组装统一查询结果。
     *
     * @param dataSourceId 数据源 ID
     * @param resultSet JDBC 查询结果
     * @param maxRows 最大返回行数
     * @return 结构化查询结果
     * @throws Exception JDBC 结果读取异常
     */
    private Map<String, Object> buildQueryResult(Long dataSourceId, ResultSet resultSet,
                                                  int maxRows) throws Exception {
        // 把SQL查询出来的结果集数据 做解析 封装成Map集合
        ResultSetMetaData metaData = resultSet.getMetaData();
        int columnCount = metaData.getColumnCount();
        List<String> columnList = new ArrayList<String>();
        for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
            columnList.add(metaData.getColumnLabel(columnIndex));
        }

        List<Map<String, Object>> rowList = new ArrayList<Map<String, Object>>();
        boolean truncated = false;
        while (resultSet.next()) {
            if (rowList.size() >= maxRows) {
                truncated = true;
                break;
            }
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
                row.put(metaData.getColumnLabel(columnIndex), resultSet.getObject(columnIndex));
            }
            rowList.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("datasource_id", dataSourceId);
        result.put("columns", columnList);
        result.put("row_count", rowList.size());
        result.put("max_rows", maxRows);
        result.put("truncated", truncated);
        // 这个是我们的结果集对象
        result.put("rows", rowList);
        return result;
    }

    /**
     * 删除字符串常量内容，避免把普通文本误判成 SQL 关键字。
     *
     * @param sql 小写 SQL
     * @return 删除字符串内容后的 SQL
     */
    private String removeStringContent(String sql) {
        StringBuilder result = new StringBuilder();
        boolean singleQuoted = false;
        boolean doubleQuoted = false;
        for (int index = 0; index < sql.length(); index++) {
            char current = sql.charAt(index);
            if (current == '\'' && !doubleQuoted && !isEscaped(sql, index)) {
                singleQuoted = !singleQuoted;
                result.append(' ');
            } else if (current == '"' && !singleQuoted && !isEscaped(sql, index)) {
                doubleQuoted = !doubleQuoted;
                result.append(' ');
            } else if (singleQuoted || doubleQuoted) {
                result.append(' ');
            } else {
                result.append(current);
            }
        }
        return result.toString();
    }

    /**
     * 判断 SQL 是否包含完整关键字。
     *
     * @param sql SQL 文本
     * @param keyword 关键字
     * @return 是否包含
     */
    private boolean containsKeyword(String sql, String keyword) {
        return sql.matches("[\\s\\S]*\\b" + keyword + "\\b[\\s\\S]*");
    }

    /**
     * 命名参数 SQL 解析结果。
     *
     * @author lzh
     */
    private static class NamedSql {

        private final String jdbcSql;
        private final List<Object> parameterValueList;

        /**
         * 创建命名参数 SQL 解析结果。
         *
         * @param jdbcSql JDBC 问号占位符 SQL
         * @param parameterValueList 有序参数值列表
         */
        NamedSql(String jdbcSql, List<Object> parameterValueList) {
            this.jdbcSql = jdbcSql;
            this.parameterValueList = parameterValueList;
        }

        /**
         * 获取 JDBC SQL。
         *
         * @return JDBC SQL
         */
        String getJdbcSql() {
            return jdbcSql;
        }

        /**
         * 获取参数值列表。
         *
         * @return 参数值列表
         */
        List<Object> getParameterValueList() {
            return parameterValueList;
        }
    }
}
