package com.lzh.mcp.models.mcp.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.models.mcp.converter.DataSourceConverter;
import com.lzh.mcp.models.mcp.datasource.ExternalDataSourcePoolManager;
import com.lzh.mcp.models.mcp.mapper.McpDataSourceMapper;
import com.lzh.mcp.models.mcp.pojo.dto.DataSourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpDataSourceEntity;
import com.lzh.mcp.models.mcp.pojo.vo.DataSourceRes;
import com.lzh.mcp.models.mcp.security.DataSourcePasswordCodec;
import com.lzh.mcp.models.mcp.service.DataSourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 数据源配置业务实现类。
 *
 * @author lzh
 */
@Service
public class DataSourceServiceImpl implements DataSourceService {

    @Autowired
    private McpDataSourceMapper dataSourceMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DataSourcePasswordCodec passwordCodec;

    @Autowired
    private ExternalDataSourcePoolManager poolManager;

    /**
     * 查询数据源列表。
     *
     * @return 数据源列表
     */
    @Override
    public List<DataSourceRes> listDataSources() {
        // 1、数据源包含连接串和数据库用户名，只允许超级管理员查看。
        adminAccessService.requireCurrentUserSuperAdmin();

        // 2、查询数据库并转换成前端可展示的数据，密码永远不返回明文。
        List<McpDataSourceEntity> entityList = dataSourceMapper.selectAll();
        List<DataSourceRes> resList = new ArrayList<DataSourceRes>();
        for (McpDataSourceEntity entity : entityList) {
            resList.add(DataSourceConverter.toRes(entity));
        }
        return resList;
    }

    /**
     * 创建数据源。
     *
     * @param currentUserId 当前登录用户 ID
     * @param req           数据源保存请求
     * @return 数据源响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataSourceRes createDataSource(Long currentUserId, DataSourceSaveReq req) {
        // 1、只有超级管理员可以新增数据源。
        adminAccessService.requireCurrentUserSuperAdmin();
        validateSaveReq(req, true);
        if (dataSourceMapper.selectByDatasourceKey(req.getDatasourceKey().trim()) != null) {
            BusinessException.of(400, "数据源 Key 已存在，请换一个");
        }

        // 2、组装实体并写入数据库。
        McpDataSourceEntity entity = DataSourceConverter.toEntity(req);
        // 对密码进行加密
        entity.setPasswordEncrypted(passwordCodec.encrypt(req.getPassword()));
        // 最后的操作人ID
        entity.setLastOperatorId(currentUserId);
        normalizeEntity(entity);
        dataSourceMapper.insert(entity);

        // 3、返回保存后的数据源信息。
        return DataSourceConverter.toRes(dataSourceMapper.selectById(entity.getId()));
    }

    /**
     * 修改数据源。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            数据源 ID
     * @param req           数据源保存请求
     * @return 数据源响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataSourceRes updateDataSource(Long currentUserId, Long id, DataSourceSaveReq req) {
        // 1、只有超级管理员可以修改数据源。
        adminAccessService.requireCurrentUserSuperAdmin();
        McpDataSourceEntity oldEntity = findDataSource(id);
        validateSaveReq(req, false);

        McpDataSourceEntity sameKeyEntity = dataSourceMapper.selectByDatasourceKey(req.getDatasourceKey().trim());
        if (sameKeyEntity != null && !sameKeyEntity.getId().equals(id)) {
            BusinessException.of(400, "数据源 Key 已存在，请换一个");
        }

        // 2、组装修改后的实体，密码留空时沿用原密文。
        McpDataSourceEntity entity = DataSourceConverter.toEntity(req);
        entity.setId(id);
        if (req.getPassword() == null || req.getPassword().trim().isEmpty()) {
            entity.setPasswordEncrypted(oldEntity.getPasswordEncrypted());
        } else {
            entity.setPasswordEncrypted(passwordCodec.encrypt(req.getPassword()));
        }
        entity.setLastOperatorId(currentUserId);
        normalizeEntity(entity);

        // 3、写回数据库。
        dataSourceMapper.update(entity);
        poolManager.evictPool(id);
        return DataSourceConverter.toRes(dataSourceMapper.selectById(id));
    }

    /**
     * 删除数据源。
     *
     * @param id 数据源 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDataSource(Long id) {
        // 1、只有超级管理员可以删除数据源。
        adminAccessService.requireCurrentUserSuperAdmin();
        findDataSource(id);

        // 2、删除数据源配置。
        dataSourceMapper.deleteById(id);
        poolManager.evictPool(id);
    }

    /**
     * 测试未保存的数据源连接。
     *
     * @param req 数据源保存请求
     */
    @Override
    public void testTemporaryConnection(DataSourceSaveReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();
        validateSaveReq(req, true);
        testConnection(req.getJdbcUrl(), req.getUsername(), req.getPassword(), req.getExtraJdbcProps());
    }

    /**
     * 测试已保存的数据源连接。
     *
     * @param id  数据源 ID
     * @param req 数据源保存请求
     */
    @Override
    public void testSavedConnection(Long id, DataSourceSaveReq req) {
        adminAccessService.requireCurrentUserSuperAdmin();
        McpDataSourceEntity oldEntity = findDataSource(id);
        validateSaveReq(req, false);

        String password = req.getPassword();
        if (password == null || password.trim().isEmpty()) {
            password = passwordCodec.decrypt(oldEntity.getPasswordEncrypted());
        }
        testConnection(req.getJdbcUrl(), req.getUsername(), password, req.getExtraJdbcProps());
    }

    /**
     * 查询数据源，不存在时抛出业务异常。
     *
     * @param id 数据源 ID
     * @return 数据源实体
     */
    private McpDataSourceEntity findDataSource(Long id) {
        McpDataSourceEntity entity = dataSourceMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "数据源不存在");
        }
        return entity;
    }

    /**
     * 校验数据源保存请求。
     *
     * @param req              保存请求
     * @param passwordRequired 是否必须填写密码
     */
    private void validateSaveReq(DataSourceSaveReq req, boolean passwordRequired) {
        if (req == null) {
            BusinessException.of(400, "数据源请求不能为空");
        }
        if (req.getName() == null || req.getName().trim().isEmpty()) {
            BusinessException.of(400, "数据源名称不能为空");
        }
        if (req.getDatasourceKey() == null || req.getDatasourceKey().trim().isEmpty()) {
            BusinessException.of(400, "数据源 Key 不能为空");
        }
        if (req.getJdbcUrl() == null || req.getJdbcUrl().trim().isEmpty()) {
            BusinessException.of(400, "JDBC URL 不能为空");
        }
        if (req.getUsername() == null || req.getUsername().trim().isEmpty()) {
            BusinessException.of(400, "数据库用户名不能为空");
        }
        if (passwordRequired && (req.getPassword() == null || req.getPassword().trim().isEmpty())) {
            BusinessException.of(400, "数据库密码不能为空");
        }
        String dbType = req.getDbType() == null ? "MYSQL" : req.getDbType().trim().toUpperCase();
        if (!"MYSQL".equals(dbType) && !"TIDB".equals(dbType)) {
            BusinessException.of(400, "当前只支持 MYSQL 和 TIDB 数据源");
        }
        if (!req.getJdbcUrl().trim().startsWith("jdbc:mysql:")) {
            BusinessException.of(400, "MYSQL 和 TIDB 数据源必须使用 jdbc:mysql: 开头的 JDBC URL");
        }
        normalizeJsonObject(req.getExtraJdbcProps(), "额外 JDBC 参数");
    }

    /**
     * 规范化数据源实体。
     *
     * @param entity 数据源实体
     */
    private void normalizeEntity(McpDataSourceEntity entity) {
        entity.setName(entity.getName().trim());
        entity.setDatasourceKey(entity.getDatasourceKey().trim());
        entity.setDbType(entity.getDbType() == null || entity.getDbType().trim().isEmpty() ? "MYSQL" : entity.getDbType().trim().toUpperCase());
        entity.setJdbcUrl(entity.getJdbcUrl().trim());
        entity.setUsername(entity.getUsername().trim());
        entity.setExtraJdbcProps(normalizeJsonObject(entity.getExtraJdbcProps(), "额外 JDBC 参数"));
        entity.setDescription(entity.getDescription() == null ? "" : entity.getDescription());
        // 数据源表使用 0/1 两态，兼容课件示例中其他非 0 发布状态并统一落库为 1。
        Integer publishStatus = entity.getPublishStatus();
        entity.setPublishStatus(publishStatus == null || Integer.valueOf(0).equals(publishStatus) ? 0 : 1);
    }

    /**
     * 测试 JDBC 连接是否可用。
     *
     * @param jdbcUrl        JDBC URL
     * @param username       用户名
     * @param password       密码
     * @param extraJdbcProps 额外 JDBC 参数
     */
    private void testConnection(String jdbcUrl, String username, String password, String extraJdbcProps) {
        Properties properties = new Properties();
        properties.put("user", username);
        properties.put("password", password == null ? "" : password);
        Map<String, Object> extraMap = parseJsonObject(extraJdbcProps);
        for (Map.Entry<String, Object> entry : extraMap.entrySet()) {
            if (entry.getValue() != null) {
                properties.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }

        try (Connection ignored = DriverManager.getConnection(jdbcUrl, properties)) {
            // 能够获取连接就说明配置可用。
        } catch (Exception exception) {
            BusinessException.of(400, "数据源连接失败：" + exception.getMessage());
        }
    }

    /**
     * 规范化 JSON 对象文本。
     *
     * @param json      JSON 文本
     * @param fieldName 字段名
     * @return JSON 对象文本
     */
    private String normalizeJsonObject(String json, String fieldName) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return "{}";
            }
            objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
            return json;
        } catch (Exception exception) {
            BusinessException.of(400, fieldName + "必须是 JSON 对象");
            return "{}";
        }
    }

    /**
     * 解析 JSON 对象。
     *
     * @param json JSON 文本
     * @return JSON Map
     */
    private Map<String, Object> parseJsonObject(String json) {
        try {
            return objectMapper.readValue(normalizeJsonObject(json, "额外 JDBC 参数"), new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception exception) {
            BusinessException.of(400, "额外 JDBC 参数必须是 JSON 对象");
            return null;
        }
    }

}
