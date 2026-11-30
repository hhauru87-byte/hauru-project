package com.lzh.mcp.models.mcp.tool;

import com.lzh.mcp.models.mcp.constant.McpToolNameConstant;
import com.lzh.mcp.models.mcp.datasource.ExternalDataSourceSqlExecutor;
import com.lzh.mcp.models.mcp.mapper.McpDataSourceMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpDataSourceEntity;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 外部数据源只读查询 MCP 工具。
 *
 * @author lzh
 */
@Component
public class DataSourceTools {

    @Autowired
    private McpDataSourceMapper dataSourceMapper;

    @Autowired
    private ExternalDataSourceSqlExecutor sqlExecutor;

    /**
     * 查询已发布数据源摘要，不返回 JDBC 地址、用户名和密码。
     *
     * @return 已发布数据源摘要列表
     */
    @Tool(name = McpToolNameConstant.LIST_DATA_SOURCES,
            description = "列出已发布的外部数据源，只返回数据源 ID、Key、名称、类型和说明，不返回连接信息或密码。")
    public List<Map<String, Object>> listDataSources() {
        // 查询所有的已经发布的数据源列表
        List<McpDataSourceEntity> entityList = dataSourceMapper.selectPublished();
        List<Map<String, Object>> resultList = new ArrayList<Map<String, Object>>();
        for (McpDataSourceEntity entity : entityList) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("datasource_id", entity.getId());
            item.put("datasource_key", entity.getDatasourceKey());
            item.put("name", entity.getName());
            item.put("db_type", entity.getDbType());
            item.put("description", entity.getDescription());
            resultList.add(item);
        }
        return resultList;
    }

    /**
     * 在指定已发布数据源上执行受控只读查询。
     *
     * @param datasourceId 数据源 ID
     * @param sql 单条 SELECT SQL
     * @param limit 最大返回行数，默认 100，最大 500
     * @return 结构化查询结果
     */
    @Tool(name = McpToolNameConstant.QUERY_DATA_SOURCE,
            description = "在指定已发布数据源上执行单条只读 SELECT 查询，禁止危险 SQL，默认返回 100 行，最多返回 500 行。")
    public Map<String, Object> queryDataSource(
            @ToolParam(description = "数据源 ID，可从 list_data_sources 获取") Long datasourceId,
            @ToolParam(description = "单条 SELECT SQL，不允许包含分号") String sql,
            @ToolParam(description = "最大返回行数，默认 100，最大 500", required = false) Integer limit) {
        return sqlExecutor.query(datasourceId, sql, limit);
    }
}
