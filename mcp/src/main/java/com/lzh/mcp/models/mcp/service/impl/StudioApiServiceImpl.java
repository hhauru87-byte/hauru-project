package com.lzh.mcp.models.mcp.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.models.mcp.constant.McpCapabilityConstant;
import com.lzh.mcp.models.mcp.converter.RequestConfigConverter;
import com.lzh.mcp.models.mcp.mapper.McpCommunityLikeMapper;
import com.lzh.mcp.models.mcp.mapper.McpRequestConfigMapper;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioApiTemporaryDebugReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiDebugRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;
import com.lzh.mcp.models.mcp.service.RequestConfigExecuteService;
import com.lzh.mcp.models.mcp.service.StudioApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 创作空间 API 业务实现类。
 *
 * @author lzh
 */
@Service
public class StudioApiServiceImpl implements StudioApiService {

    @Autowired
    private McpRequestConfigMapper requestConfigMapper;

    @Autowired
    private RequestConfigExecuteService requestConfigExecuteService;

    @Autowired
    private McpCommunityLikeMapper communityLikeMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询管理后台 API 配置列表。
     *
     * @return API 配置列表
     */
    @Override
    public List<StudioApiRes> listAdminApis(Long currentUserId) {
        List<McpRequestConfigEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = requestConfigMapper.selectAll();
        } else {
            entityList = requestConfigMapper.selectStudioList(currentUserId);
        }
        List<StudioApiRes> resList = new ArrayList<StudioApiRes>();
        for (McpRequestConfigEntity entity : entityList) {
            resList.add(RequestConfigConverter.toRes(entity));
        }
        return resList;
    }

    /**
     * 查询创作空间 API 列表。
     *
     * @param currentUserId 当前登录用户 ID
     * @return API 列表
     */
    @Override
    public List<StudioApiRes> listStudioApis(Long currentUserId) {
        List<McpRequestConfigEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = requestConfigMapper.selectAll();
        } else {
            entityList = requestConfigMapper.selectStudioList(currentUserId);
        }
        List<StudioApiRes> resList = new ArrayList<StudioApiRes>();
        for (McpRequestConfigEntity entity : entityList) {
            resList.add(RequestConfigConverter.toRes(entity));
        }
        return resList;
    }

    /**
     * 创建 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param req           API 保存请求
     * @return API 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioApiRes createApi(Long currentUserId, StudioApiSaveReq req) {
        // 1、校验保存请求。
        validateSaveReq(req);
        if (requestConfigMapper.selectByConfigKey(req.getConfigKey().trim()) != null) {
            BusinessException.of(400, "配置 Key 已存在，请换一个");
        }

        // 2、组装 API 配置实体，新建时默认是草稿。
        McpRequestConfigEntity entity = RequestConfigConverter.toEntity(req);
        entity.setCreatorId(currentUserId);
        entity.setPublishStatus(McpCapabilityConstant.PUBLISH_STATUS_DRAFT);
        normalizeEntity(entity);

        // 3、保存到 mcp_request_config。
        requestConfigMapper.insert(entity);
        return RequestConfigConverter.toRes(entity);
    }

    /**
     * 修改 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     * @param req           API 保存请求
     * @return API 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioApiRes updateApi(Long currentUserId, Long id, StudioApiSaveReq req) {
        // 1、查询并校验原 API。
        McpRequestConfigEntity oldEntity = findOwnApi(currentUserId, id);
        validateSaveReq(req);

        McpRequestConfigEntity exists = requestConfigMapper.selectByConfigKey(req.getConfigKey().trim());
        if (exists != null && !exists.getId().equals(id)) {
            BusinessException.of(400, "配置 Key 已存在，请换一个");
        }

        // 2、更新配置内容，但保留创建者和发布状态。
        McpRequestConfigEntity entity = RequestConfigConverter.toEntity(req);
        entity.setId(id);
        entity.setCreatorId(oldEntity.getCreatorId());
        entity.setPublishStatus(oldEntity.getPublishStatus());
        normalizeEntity(entity);

        // 3、写回数据库。
        requestConfigMapper.update(entity);
        return RequestConfigConverter.toRes(requestConfigMapper.selectById(id));
    }

    /**
     * 删除 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteApi(Long currentUserId, Long id) {
        findOwnApi(currentUserId, id);
        communityLikeMapper.deleteByTarget(McpCapabilityConstant.LIKE_TARGET_API, String.valueOf(id));
        requestConfigMapper.deleteById(id);
    }

    /**
     * 调试未保存的 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param req           临时调试请求
     * @return 调试响应
     */
    @Override
    public StudioApiDebugRes debugTemporary(Long currentUserId, StudioApiTemporaryDebugReq req) {
        validateSaveReq(req);
        McpRequestConfigEntity entity = RequestConfigConverter.toEntity(req);
        entity.setCreatorId(currentUserId);
        entity.setPublishStatus(McpCapabilityConstant.PUBLISH_STATUS_DRAFT);
        normalizeEntity(entity);
        return executeDebug(entity, req.getParams());
    }

    /**
     * 调试已保存的 API 配置。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     * @param req           调试请求
     * @return 调试响应
     */
    @Override
    public StudioApiDebugRes debugSaved(Long currentUserId, Long id, StudioApiDebugReq req) {
        McpRequestConfigEntity entity = findOwnApi(currentUserId, id);
        return executeDebug(entity, req == null ? null : req.getParams());
    }

    /**
     * 发布 API。
     *
     * @param currentUserId 当前登录用户 ID
     * @param id            API ID
     * @param publishStatus 发布状态
     * @return API 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioApiRes publishApi(Long currentUserId, Long id, Integer publishStatus) {
        // 1、查询自己的 API。
        McpRequestConfigEntity entity = findOwnApi(currentUserId, id);

        // 2、设置发布状态和启用状态。
        entity.setPublishStatus(publishStatus);
        if (McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(publishStatus)) {
            entity.setIsEnabled(McpCapabilityConstant.DISABLED);
        } else {
            entity.setIsEnabled(McpCapabilityConstant.ENABLED);
        }

        // 3、保存发布状态。
        requestConfigMapper.update(entity);
        return RequestConfigConverter.toRes(requestConfigMapper.selectById(id));
    }

    /**
     * 执行 API 调试。
     *
     * @param entity API 配置实体
     * @param params 调试参数
     * @return 调试响应
     */
    private StudioApiDebugRes executeDebug(McpRequestConfigEntity entity, Map<String, Object> params) {
        long startTime = System.currentTimeMillis();
        StudioApiDebugRes res = new StudioApiDebugRes();
        try {
            Object result = requestConfigExecuteService.executeTemporary(entity, params);
            res.setSuccess(true);
            res.setResult(result);
        } catch (Exception exception) {
            res.setSuccess(false);
            res.setErrorMessage(exception.getMessage());
        }
        res.setDurationMs(System.currentTimeMillis() - startTime);
        return res;
    }

    /**
     * 查询当前用户自己的 API。
     *
     * @param currentUserId 当前用户 ID
     * @param id            API ID
     * @return API 配置实体
     */
    private McpRequestConfigEntity findOwnApi(Long currentUserId, Long id) {
        McpRequestConfigEntity entity = requestConfigMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "API 配置不存在");
        }
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            return entity;
        }
        if (currentUserId != null && entity.getCreatorId() != null && !currentUserId.equals(entity.getCreatorId())) {
            BusinessException.of(403, "只能操作自己创建的 API");
        }
        return entity;
    }

    /**
     * 校验 API 保存请求。
     *
     * @param req API 保存请求
     */
    private void validateSaveReq(StudioApiSaveReq req) {
        if (req == null) {
            BusinessException.of(400, "API 请求不能为空");
        }
        if (req.getConfigKey() == null || req.getConfigKey().trim().isEmpty()) {
            BusinessException.of(400, "配置 Key 不能为空");
        }
        if (req.getName() == null || req.getName().trim().isEmpty()) {
            BusinessException.of(400, "API 名称不能为空");
        }
        if (req.getUrl() == null || req.getUrl().trim().isEmpty()) {
            BusinessException.of(400, "API URL 不能为空");
        }
    }

    /**
     * 规范化 API 配置实体。
     *
     * @param entity API 配置实体
     */
    private void normalizeEntity(McpRequestConfigEntity entity) {
        entity.setConfigKey(entity.getConfigKey().trim());
        entity.setName(entity.getName().trim());
        entity.setType(entity.getType() == null || entity.getType().trim().isEmpty() ? "HTTP" : entity.getType().trim());
        entity.setMethod(entity.getMethod() == null || entity.getMethod().trim().isEmpty() ? "GET" : entity.getMethod().trim().toUpperCase());
        entity.setHeaders(normalizeJsonObject(entity.getHeaders(), "Headers"));
        entity.setParamsDefault(normalizeJsonObject(entity.getParamsDefault(), "默认参数"));
        entity.setArgsSchema(normalizeJsonObject(entity.getArgsSchema(), "参数 Schema"));
        entity.setBodyTemplate(entity.getBodyTemplate() == null ? "" : entity.getBodyTemplate());
        entity.setConnectTimeoutMs(entity.getConnectTimeoutMs() == null ? 5000 : entity.getConnectTimeoutMs());
        entity.setReadTimeoutMs(entity.getReadTimeoutMs() == null ? 15000 : entity.getReadTimeoutMs());
        entity.setRateLimitPerMinute(entity.getRateLimitPerMinute() == null ? 0 : entity.getRateLimitPerMinute());
        entity.setIsEnabled(entity.getIsEnabled() == null ? 1 : entity.getIsEnabled());
        if (entity.getRequestId() == null || entity.getRequestId().trim().isEmpty()) {
            entity.setRequestId(nextRequestId());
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
     * 生成接口 ID。
     *
     * @return 接口 ID
     */
    private String nextRequestId() {
        long seed = System.currentTimeMillis() % 10000000000L;
        String requestId = String.format("API%010d", seed);
        while (requestConfigMapper.selectByRequestId(requestId) != null) {
            seed++;
            requestId = String.format("API%010d", seed);
        }
        return requestId;
    }

}
