package com.lzh.mcp.models.mcp.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.models.mcp.constant.McpCapabilityConstant;
import com.lzh.mcp.models.mcp.converter.DynamicToolConverter;
import com.lzh.mcp.models.mcp.mapper.McpCommunityLikeMapper;
import com.lzh.mcp.models.mcp.mapper.McpDataSourceMapper;
import com.lzh.mcp.models.mcp.mapper.McpDynamicToolMapper;
import com.lzh.mcp.models.mcp.mapper.McpRequestConfigMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserToolSelectionMapper;
import com.lzh.mcp.models.mcp.pojo.dto.GroovyScriptContext;
import com.lzh.mcp.models.mcp.pojo.dto.StudioToolDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioToolSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpDataSourceEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import com.lzh.mcp.models.mcp.pojo.vo.GroovyScriptResult;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolDebugRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolRes;
import com.lzh.mcp.models.mcp.service.GroovyScriptExecuteService;
import com.lzh.mcp.models.mcp.service.StudioToolService;
import com.lzh.mcp.models.rbac.mapper.McpRoleToolMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 创作空间动态工具业务实现类。
 *
 * @author lzh
 */
@Service
public class StudioToolServiceImpl implements StudioToolService {
    private static final int STUDIO_COLUMN_COUNT = 5;

    @Autowired
    private McpDynamicToolMapper dynamicToolMapper;

    @Autowired
    private McpRequestConfigMapper requestConfigMapper;

    @Autowired
    private McpDataSourceMapper dataSourceMapper;

    @Autowired
    private McpRoleToolMapper roleToolMapper;

    @Autowired
    private McpUserToolSelectionMapper toolSelectionMapper;

    @Autowired
    private McpCommunityLikeMapper communityLikeMapper;

    @Autowired
    private GroovyScriptExecuteService groovyScriptExecuteService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询动态工具列表。
     *
     * @return 动态工具列表
     */
    @Override
    public List<StudioToolRes> listTools(Long currentUserId) {
        assertStudioSchema();

        List<McpDynamicToolEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = dynamicToolMapper.selectAll();
        } else {
            entityList = dynamicToolMapper.selectStudioList(currentUserId);
        }
        List<StudioToolRes> resList = new ArrayList<StudioToolRes>();
        for (McpDynamicToolEntity entity : entityList) {
            resList.add(DynamicToolConverter.toStudioRes(entity));
        }
        return resList;
    }

    /**
     * 创建动态工具。
     *
     * @param req 动态工具保存请求
     * @return 动态工具响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioToolRes createTool(Long currentUserId, StudioToolSaveReq req) {
        assertStudioSchema();

        // 1、校验工具保存请求。
        validateSaveReq(req);
        if (dynamicToolMapper.selectByToolName(req.getToolName().trim()) != null) {
            BusinessException.of(400, "工具名已存在，请换一个");
        }

        // 2、组装并规范化动态工具实体。
        McpDynamicToolEntity entity = DynamicToolConverter.toEntity(req);
        entity.setCreatorId(currentUserId);
        normalizeEntity(entity);

        // 3、保存动态工具。
        dynamicToolMapper.insert(entity);
        return DynamicToolConverter.toStudioRes(entity);
    }

    /**
     * 修改动态工具。
     *
     * @param id  动态工具 ID
     * @param req 动态工具保存请求
     * @return 动态工具响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioToolRes updateTool(Long currentUserId, Long id, StudioToolSaveReq req) {
        assertStudioSchema();

        // 1、查询旧工具并校验请求。
        McpDynamicToolEntity oldEntity = findById(id);
        checkCanManageTool(currentUserId, oldEntity);
        validateSaveReq(req);

        McpDynamicToolEntity exists = dynamicToolMapper.selectByToolName(req.getToolName().trim());
        if (exists != null && !exists.getId().equals(id)) {
            BusinessException.of(400, "工具名已存在，请换一个");
        }

        // 2、更新工具配置。
        McpDynamicToolEntity entity = DynamicToolConverter.toEntity(req);
        entity.setId(oldEntity.getId());
        entity.setCreatorId(oldEntity.getCreatorId());
        normalizeEntity(entity);
        dynamicToolMapper.update(entity);
        return DynamicToolConverter.toStudioRes(dynamicToolMapper.selectById(id));
    }

    /**
     * 删除动态工具。
     *
     * @param id 动态工具 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTool(Long currentUserId, Long id) {
        McpDynamicToolEntity entity = findById(id);
        checkCanManageTool(currentUserId, entity);
        roleToolMapper.deleteByToolName(entity.getToolName());
        toolSelectionMapper.deleteByToolName(entity.getToolName());
        communityLikeMapper.deleteByTarget(McpCapabilityConstant.LIKE_TARGET_DYNAMIC_TOOL, String.valueOf(id));
        dynamicToolMapper.deleteById(id);
    }

    /**
     * 调试未保存的动态工具。
     *
     * @param currentUserId 当前用户 ID
     * @param username      当前用户名
     * @param req           调试请求
     * @return 调试响应
     */
    @Override
    public StudioToolDebugRes debugTemporary(Long currentUserId, String username, StudioToolDebugReq req) {
        assertStudioSchema();

        if (req == null || req.getTool() == null) {
            BusinessException.of(400, "工具配置不能为空");
        }
        // 把客户端传递过来的参数 转换成 数据库表对应的实体类
        McpDynamicToolEntity entity = DynamicToolConverter.toEntity(req.getTool());
        // 帮我们做了数据的校验 和 数据的封装
        normalizeEntity(entity);
        return executeDebug(currentUserId, username, entity, req.getParams());
    }

    /**
     * 调试已保存的动态工具。
     *
     * @param currentUserId 当前用户 ID
     * @param username      当前用户名
     * @param id            动态工具 ID
     * @param req           调试请求
     * @return 调试响应
     */
    @Override
    public StudioToolDebugRes debugSaved(Long currentUserId, String username, Long id, StudioToolDebugReq req) {
        assertStudioSchema();

        McpDynamicToolEntity entity = findById(id);
        checkCanManageTool(currentUserId, entity);
        return executeDebug(currentUserId, username, entity, req == null ? null : req.getParams());
    }

    /**
     * 发布动态工具。
     *
     * @param id            动态工具 ID
     * @param publishStatus 发布状态
     * @return 动态工具响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioToolRes publishTool(Long currentUserId, Long id, Integer publishStatus) {
        assertStudioSchema();

        // 1、确认动态工具存在。
        McpDynamicToolEntity entity = findById(id);
        checkCanManageTool(currentUserId, entity);

        // 2、草稿状态禁用，上线状态启用。
        Integer enabled = McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(publishStatus)
                ? McpCapabilityConstant.DISABLED : McpCapabilityConstant.ENABLED;
        dynamicToolMapper.updatePublishStatus(id, enabled, publishStatus);
        return DynamicToolConverter.toStudioRes(dynamicToolMapper.selectById(id));
    }

    /**
     * 执行动态工具调试。
     *
     * @param currentUserId 当前用户 ID
     * @param username      当前用户名
     * @param entity        动态工具实体
     * @param params        调试参数
     * @return 调试响应
     */
    private StudioToolDebugRes executeDebug(Long currentUserId, String username,
                                            McpDynamicToolEntity entity, Map<String, Object> params) {
        // 把客户端传递过来的参数封装成Groovy的上下文对象
        GroovyScriptContext context = new GroovyScriptContext();
        context.setParams(params);
        context.setUserId(currentUserId);
        context.setUserName(username);
        context.setToolName(entity.getToolName());
        context.setLinkedRequestKeyList(parseStringList(entity.getLinkedRequestKeys(), "API 白名单"));
        context.setLinkedDataSourceIdList(parseLongList(entity.getLinkedDataSourceIds(), "数据源白名单"));
        context.setTimeoutMs(30000L);
        // 执行Groovy的脚本
        GroovyScriptResult scriptResult = groovyScriptExecuteService.execute(entity.getGroovyScript(), context);
        // 封装一个响应对象 直接响应给客户端
        StudioToolDebugRes res = new StudioToolDebugRes();
        res.setSuccess(scriptResult.getSuccess());
        res.setResult(scriptResult.getResult());
        res.setErrorMessage(scriptResult.getErrorMessage());
        res.setDurationMs(scriptResult.getDurationMs());
        return res;
    }

    /**
     * 校验动态工具创作表结构是否已经完成升级。
     */
    private void assertStudioSchema() {
        Integer columnCount = dynamicToolMapper.countStudioColumns();
        if (columnCount == null || columnCount < STUDIO_COLUMN_COUNT) {
            BusinessException.of(500, "动态 Tool 表结构尚未升级，请先执行 src/main/resources/db/day03-dynamic-tool-upgrade.sql");
        }
    }

    /**
     * 查询动态工具。
     *
     * @param id 动态工具 ID
     * @return 动态工具实体
     */
    private McpDynamicToolEntity findById(Long id) {
        McpDynamicToolEntity entity = dynamicToolMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "动态 Tool 不存在");
        }
        return entity;
    }

    /**
     * 校验当前用户是否可以管理动态工具。
     *
     * @param currentUserId 当前用户 ID
     * @param entity        动态工具实体
     */
    private void checkCanManageTool(Long currentUserId, McpDynamicToolEntity entity) {
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            return;
        }
        if (currentUserId == null || entity.getCreatorId() == null || !currentUserId.equals(entity.getCreatorId())) {
            BusinessException.of(403, "只能操作自己创建的 Tool");
        }
    }

    /**
     * 校验动态工具保存请求。
     *
     * @param req 动态工具保存请求
     */
    private void validateSaveReq(StudioToolSaveReq req) {
        if (req == null) {
            BusinessException.of(400, "动态 Tool 请求不能为空");
        }
        if (req.getToolName() == null || req.getToolName().trim().isEmpty()) {
            BusinessException.of(400, "工具名不能为空");
        }
        if (req.getToolDescription() == null || req.getToolDescription().trim().isEmpty()) {
            BusinessException.of(400, "工具描述不能为空");
        }
        if (req.getInputSchema() == null || req.getInputSchema().trim().isEmpty()) {
            BusinessException.of(400, "inputSchema 不能为空");
        }
        if (req.getGroovyScript() == null || req.getGroovyScript().trim().isEmpty()) {
            BusinessException.of(400, "Groovy 脚本不能为空");
        }
    }

    /**
     * 规范化动态工具实体。
     *
     * @param entity 动态工具实体
     */
    private void normalizeEntity(McpDynamicToolEntity entity) {
        entity.setToolName(entity.getToolName().trim());
        entity.setToolDescription(entity.getToolDescription().trim());
        // 校验 客户端传递过来的 inputSchema 是否是JSON格式的
        validateJsonObject(entity.getInputSchema(), "inputSchema");
        // 解析客户端传递过来的 API对应的configKey
        List<String> requestKeyList = parseStringList(entity.getLinkedRequestKeys(), "API 白名单");
        // 校验  API对应的configKey 是否存在
        validateRequestKeys(requestKeyList);
        entity.setLinkedRequestKeys(toJson(requestKeyList));
        // 解析并校验动态 Tool 允许访问的数据源白名单。
        if (entity.getLinkedDataSourceIds() == null || entity.getLinkedDataSourceIds().trim().isEmpty()) {
            entity.setLinkedDataSourceIds("[]");
        }
        List<Long> dataSourceIdList = parseLongList(entity.getLinkedDataSourceIds(), "数据源白名单");
        validateDataSourceIds(dataSourceIdList);
        entity.setLinkedDataSourceIds(toJson(dataSourceIdList));
        // 默认给当前的Tool设置一个草稿的状态
        if (entity.getPublishStatus() == null) {
            entity.setPublishStatus(McpCapabilityConstant.PUBLISH_STATUS_DRAFT);
        }
        // 是否发布 默认是不发布
        if (McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(entity.getPublishStatus())) {
            entity.setIsEnabled(McpCapabilityConstant.DISABLED);
        } else {
            entity.setIsEnabled(McpCapabilityConstant.ENABLED);
        }
    }

    /**
     * 校验 API 白名单。
     *
     * @param requestKeyList API Key 列表
     */
    private void validateRequestKeys(List<String> requestKeyList) {
        for (String key : requestKeyList) {
            McpRequestConfigEntity config = requestConfigMapper.selectByConfigKey(key);
            if (config == null) {
                BusinessException.of(400, "API 配置不存在: " + key);
            }
            if (config.getPublishStatus() == null
                    || McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(config.getPublishStatus())) {
                BusinessException.of(400, "API 配置尚未上线: " + key);
            }
        }
    }

    /**
     * 校验动态工具绑定的数据源白名单。
     *
     * @param dataSourceIdList 数据源 ID 列表
     */
    private void validateDataSourceIds(List<Long> dataSourceIdList) {
        for (Long dataSourceId : dataSourceIdList) {
            if (dataSourceId == null) {
                BusinessException.of(400, "数据源 ID 不能为空");
            }
            McpDataSourceEntity dataSource = dataSourceMapper.selectById(dataSourceId);
            if (dataSource == null) {
                BusinessException.of(400, "数据源不存在: " + dataSourceId);
            }
            if (!Integer.valueOf(1).equals(dataSource.getPublishStatus())) {
                BusinessException.of(400, "数据源尚未发布: " + dataSourceId);
            }
        }
    }

    /**
     * 校验 JSON 对象。
     *
     * @param json      JSON 文本
     * @param fieldName 字段名
     */
    private void validateJsonObject(String json, String fieldName) {
        try {
            // 直接使用JSON的工具去读取 如果读取出现了异常 说明JSON格式是错误的
            objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception exception) {
            BusinessException.of(400, fieldName + "必须是 JSON 对象");
        }
    }

    /**
     * 解析字符串数组 JSON。
     *
     * @param json      JSON 文本
     * @param fieldName 字段名
     * @return 字符串列表
     */
    private List<String> parseStringList(String json, String fieldName) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new ArrayList<String>();
            }
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception exception) {
            BusinessException.of(400, fieldName + "必须是字符串 JSON 数组");
            return new ArrayList<String>();
        }
    }

    /**
     * 解析数据源 ID 数组 JSON。
     *
     * @param json JSON 文本
     * @param fieldName 字段名
     * @return 数据源 ID 列表
     */
    private List<Long> parseLongList(String json, String fieldName) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new ArrayList<Long>();
            }
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {
            });
        } catch (Exception exception) {
            BusinessException.of(400, fieldName + "必须是数字 JSON 数组");
            return new ArrayList<Long>();
        }
    }

    /**
     * 把对象转换成 JSON 字符串。
     *
     * @param value 原始对象
     * @return JSON 字符串
     */
    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            BusinessException.of(400, "JSON 序列化失败");
            return "[]";
        }
    }

}
