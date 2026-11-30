package com.lzh.mcp.models.mcp.datasource;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.models.mcp.mapper.McpDataSourceMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpDataSourceEntity;
import com.lzh.mcp.models.mcp.security.DataSourcePasswordCodec;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 外部数据源连接池管理器，按数据源 ID 复用并释放 Hikari 连接池。
 *
 * @author lzh
 */
@Component
public class ExternalDataSourcePoolManager {

    private static final Integer PUBLISHED = 1;

    @Autowired
    private McpDataSourceMapper dataSourceMapper;

    @Autowired
    private DataSourcePasswordCodec passwordCodec;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${bear.datasource.external.pool-max-size:5}")
    private int poolMaxSize;

    private final Map<Long, HikariDataSource> poolMap = new ConcurrentHashMap<Long, HikariDataSource>();

    /**
     * 获取已发布数据源对应的连接池。
     *
     * @param dataSourceId 数据源 ID
     * @return Hikari 数据源连接池
     */
    public synchronized HikariDataSource getPool(Long dataSourceId) {
        // 根据ID查询数据源的详情 里面有 数据库的连接信息
        McpDataSourceEntity entity = dataSourceMapper.selectById(dataSourceId);
        if (entity == null) {
            throw new IllegalArgumentException("数据源不存在: " + dataSourceId);
        }
        if (!PUBLISHED.equals(entity.getPublishStatus())) {
            throw new IllegalArgumentException("数据源未发布: " + dataSourceId);
        }

        HikariDataSource oldPool = poolMap.get(dataSourceId);
        if (oldPool != null && !oldPool.isClosed()) {
            return oldPool;
        }

        // 根据数据库的连接信息 创建一个 Hikari的连接池
        HikariDataSource newPool = buildPool(entity);
        poolMap.put(dataSourceId, newPool);
        return newPool;
    }

    /**
     * 删除指定数据源的旧连接池。
     * <p>
     * 数据源连接信息修改或配置删除后调用，保证下一次查询使用最新配置。
     *
     * @param dataSourceId 数据源 ID
     */
    public synchronized void evictPool(Long dataSourceId) {
        HikariDataSource dataSource = poolMap.remove(dataSourceId);
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    /**
     * 根据数据库配置创建外部连接池。
     *
     * @param entity 数据源配置实体
     * @return Hikari 数据源连接池
     */
    private HikariDataSource buildPool(McpDataSourceEntity entity) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("Mcp12ExternalDataSource-" + entity.getId());
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(entity.getJdbcUrl());
        config.setUsername(entity.getUsername());
        config.setPassword(passwordCodec.decrypt(entity.getPasswordEncrypted()));
        config.setMaximumPoolSize(Math.max(1, poolMaxSize));
        config.setMinimumIdle(0);
        config.setConnectionTimeout(10000L);
        config.setValidationTimeout(3000L);
        config.setIdleTimeout(600000L);
        config.setMaxLifetime(1800000L);
        applyExtraProperties(config, entity.getExtraJdbcProps());
        return new HikariDataSource(config);
    }

    /**
     * 把 JSON 格式的额外 JDBC 参数添加到连接池配置。
     *
     * @param config         Hikari 连接池配置
     * @param extraJdbcProps 额外 JDBC 参数 JSON
     */
    private void applyExtraProperties(HikariConfig config, String extraJdbcProps) {
        Map<String, Object> propertyMap = parseExtraProperties(extraJdbcProps);
        for (Map.Entry<String, Object> entry : propertyMap.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                config.addDataSourceProperty(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
    }

    /**
     * 解析额外 JDBC 参数。
     *
     * @param extraJdbcProps 额外 JDBC 参数 JSON
     * @return JDBC 参数 Map
     */
    private Map<String, Object> parseExtraProperties(String extraJdbcProps) {
        if (extraJdbcProps == null || extraJdbcProps.trim().isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        try {
            return objectMapper.readValue(extraJdbcProps, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception exception) {
            throw new IllegalArgumentException("额外 JDBC 参数格式错误", exception);
        }
    }

    /**
     * 应用关闭时释放全部外部数据源连接池。
     */
    @PreDestroy
    public synchronized void shutdown() {
        for (HikariDataSource dataSource : poolMap.values()) {
            if (dataSource != null && !dataSource.isClosed()) {
                dataSource.close();
            }
        }
        poolMap.clear();
    }
}
