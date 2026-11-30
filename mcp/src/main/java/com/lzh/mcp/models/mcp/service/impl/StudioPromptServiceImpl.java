package com.lzh.mcp.models.mcp.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.models.mcp.constant.McpCapabilityConstant;
import com.lzh.mcp.models.mcp.converter.PromptTemplateConverter;
import com.lzh.mcp.models.mcp.mapper.McpCommunityLikeMapper;
import com.lzh.mcp.models.mcp.mapper.McpPromptTemplateMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserPromptSelectionMapper;
import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptDebugReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioPromptDebugRes;
import com.lzh.mcp.models.mcp.service.StudioPromptService;
import com.lzh.mcp.models.rbac.mapper.McpRolePromptMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 创作空间 Prompt 业务实现类。
 *
 * @author lzh
 */
@Service
public class StudioPromptServiceImpl implements StudioPromptService {
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{\\s*([A-Za-z_][A-Za-z0-9_.-]*)\\s*}}");

    @Autowired
    private McpPromptTemplateMapper promptTemplateMapper;

    @Autowired
    private McpRolePromptMapper rolePromptMapper;

    @Autowired
    private McpUserPromptSelectionMapper promptSelectionMapper;

    @Autowired
    private McpCommunityLikeMapper communityLikeMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 查询创作空间 Prompt 列表。
     *
     * @param currentUserId 当前用户 ID
     * @return Prompt 列表
     */
    @Override
    public List<PromptTemplateRes> listPrompts(Long currentUserId) {
        List<McpPromptTemplateEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = promptTemplateMapper.selectAll();
        } else {
            entityList = promptTemplateMapper.selectStudioList(currentUserId);
        }
        List<PromptTemplateRes> resList = new ArrayList<PromptTemplateRes>();
        for (McpPromptTemplateEntity entity : entityList) {
            resList.add(PromptTemplateConverter.toRes(entity));
        }
        return resList;
    }

    /**
     * 创建 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @param req Prompt 保存请求
     * @return Prompt 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PromptTemplateRes createPrompt(Long currentUserId, StudioPromptSaveReq req) {
        // 1、校验 Prompt 保存请求。
        validateSaveReq(req);
        if (promptTemplateMapper.selectByPromptName(req.getPromptName().trim()) != null) {
            BusinessException.of(400, "Prompt 名称已存在，请换一个");
        }

        // 2、组装 Prompt 实体。
        McpPromptTemplateEntity entity = PromptTemplateConverter.toEntity(req);
        entity.setCreatorId(currentUserId);
        normalizeEntity(entity);

        // 3、保存到 mcp_prompt_template。
        promptTemplateMapper.insert(entity);
        return PromptTemplateConverter.toRes(entity);
    }

    /**
     * 修改 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @param id Prompt ID
     * @param req Prompt 保存请求
     * @return Prompt 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PromptTemplateRes updatePrompt(Long currentUserId, Long id, StudioPromptSaveReq req) {
        // 1、查询并校验旧 Prompt。
        McpPromptTemplateEntity oldEntity = findOwnPrompt(currentUserId, id);
        validateSaveReq(req);
        McpPromptTemplateEntity exists = promptTemplateMapper.selectByPromptName(req.getPromptName().trim());
        if (exists != null && !exists.getId().equals(id)) {
            BusinessException.of(400, "Prompt 名称已存在，请换一个");
        }

        // 2、更新 Prompt 内容，保留创建人。
        McpPromptTemplateEntity entity = PromptTemplateConverter.toEntity(req);
        entity.setId(id);
        entity.setCreatorId(oldEntity.getCreatorId());
        normalizeEntity(entity);

        // 3、写回数据库。
        promptTemplateMapper.update(entity);
        return PromptTemplateConverter.toRes(promptTemplateMapper.selectById(id));
    }

    /**
     * 删除 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @param id Prompt ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePrompt(Long currentUserId, Long id) {
        McpPromptTemplateEntity entity = findOwnPrompt(currentUserId, id);
        rolePromptMapper.deleteByPromptName(entity.getPromptName());
        promptSelectionMapper.deleteByPromptName(entity.getPromptName());
        communityLikeMapper.deleteByTarget(McpCapabilityConstant.LIKE_TARGET_PROMPT, entity.getPromptName());
        promptTemplateMapper.deleteById(id);
    }

    /**
     * 预览 Prompt 渲染结果。
     *
     * @param req Prompt 预览请求
     * @return Prompt 预览结果
     */
    @Override
    public StudioPromptDebugRes debugPrompt(StudioPromptDebugReq req) {
        long startTime = System.currentTimeMillis();
        StudioPromptDebugRes res = new StudioPromptDebugRes();
        try {
            if (req == null || req.getPrompt() == null) {
                BusinessException.of(400, "Prompt 配置不能为空");
            }
            McpPromptTemplateEntity entity = PromptTemplateConverter.toEntity(req.getPrompt());
            normalizeEntity(entity);
            res.setSuccess(true);
            res.setRenderedContent(renderContent(entity, req.getArguments()));
        } catch (Exception exception) {
            res.setSuccess(false);
            res.setErrorMessage(exception.getMessage());
        }
        res.setDurationMs(System.currentTimeMillis() - startTime);
        return res;
    }

    /**
     * 修改 Prompt 发布状态。
     *
     * @param currentUserId 当前用户 ID
     * @param id Prompt ID
     * @param publishStatus 发布状态
     * @return Prompt 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PromptTemplateRes publishPrompt(Long currentUserId, Long id, Integer publishStatus) {
        // 1、确认只能发布自己创建的 Prompt。
        findOwnPrompt(currentUserId, id);

        // 2、草稿状态禁用，上线状态启用。
        Integer enabled = McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(publishStatus)
                ? McpCapabilityConstant.DISABLED : McpCapabilityConstant.ENABLED;
        promptTemplateMapper.updatePublishStatus(id, enabled, publishStatus);
        return PromptTemplateConverter.toRes(promptTemplateMapper.selectById(id));
    }

    /**
     * 渲染已保存的 Prompt。
     *
     * @param promptName Prompt 名称
     * @param arguments 模板参数
     * @return 渲染后的 Prompt 内容
     */
    @Override
    public String renderSavedPrompt(String promptName, Map<String, Object> arguments) {
        McpPromptTemplateEntity entity = promptTemplateMapper.selectEnabledByPromptName(promptName);
        if (entity == null) {
            BusinessException.of(404, "Prompt 不存在或未上线");
        }
        return renderContent(entity, arguments);
    }

    /**
     * 渲染 Prompt 模板正文。
     *
     * @param entity Prompt 实体
     * @param arguments 参数
     * @return 渲染后的正文
     */
    private String renderContent(McpPromptTemplateEntity entity, Map<String, Object> arguments) {
        // 1、读取模板内容。
        String content = entity.getTemplateContent() == null ? "" : entity.getTemplateContent();

        // 2、把建议工具列表渲染到 {{tools}}。
        content = content.replace("{{tools}}", toolsText(entity.getLinkedToolNames()));

        // 3、逐个替换 {{参数名}}。
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(content);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            Object value = arguments == null ? null : arguments.get(key);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(value == null ? "" : String.valueOf(value)));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    /**
     * 构建建议工具文本。
     *
     * @param linkedToolNames 建议工具 JSON 数组
     * @return 建议工具文本
     */
    private String toolsText(String linkedToolNames) {
        List<String> toolNameList = parseStringList(linkedToolNames, "建议工具");
        if (toolNameList.isEmpty()) {
            return "暂无建议工具";
        }
        StringBuilder builder = new StringBuilder();
        for (String toolName : toolNameList) {
            builder.append("- ").append(toolName).append("\n");
        }
        return builder.toString().trim();
    }

    /**
     * 查询当前用户自己的 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @param id Prompt ID
     * @return Prompt 实体
     */
    private McpPromptTemplateEntity findOwnPrompt(Long currentUserId, Long id) {
        McpPromptTemplateEntity entity = promptTemplateMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "Prompt 不存在");
        }
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            return entity;
        }
        if (currentUserId != null && entity.getCreatorId() != null && !currentUserId.equals(entity.getCreatorId())) {
            BusinessException.of(403, "只能操作自己创建的 Prompt");
        }
        return entity;
    }

    /**
     * 校验 Prompt 保存请求。
     *
     * @param req Prompt 保存请求
     */
    private void validateSaveReq(StudioPromptSaveReq req) {
        if (req == null) {
            BusinessException.of(400, "Prompt 请求不能为空");
        }
        if (req.getPromptName() == null || req.getPromptName().trim().isEmpty()) {
            BusinessException.of(400, "Prompt 名称不能为空");
        }
        if (req.getTitle() == null || req.getTitle().trim().isEmpty()) {
            BusinessException.of(400, "Prompt 标题不能为空");
        }
        if (req.getTemplateContent() == null || req.getTemplateContent().trim().isEmpty()) {
            BusinessException.of(400, "Prompt 模板内容不能为空");
        }
    }

    /**
     * 规范化 Prompt 实体。
     *
     * @param entity Prompt 实体
     */
    private void normalizeEntity(McpPromptTemplateEntity entity) {
        entity.setPromptName(entity.getPromptName().trim());
        entity.setTitle(entity.getTitle().trim());
        entity.setArgumentsSchema(toJson(parseObjectList(entity.getArgumentsSchema(), "参数定义")));
        entity.setLinkedToolNames(toJson(parseStringList(entity.getLinkedToolNames(), "建议工具")));
        if (entity.getPublishStatus() == null) {
            entity.setPublishStatus(McpCapabilityConstant.PUBLISH_STATUS_DRAFT);
        }
        entity.setIsEnabled(McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(entity.getPublishStatus())
                ? McpCapabilityConstant.DISABLED : McpCapabilityConstant.ENABLED);
    }

    /**
     * 解析字符串数组。
     *
     * @param json JSON 数组文本
     * @param fieldName 字段名
     * @return 字符串列表
     */
    private List<String> parseStringList(String json, String fieldName) {
        List<String> result = new ArrayList<String>();
        try {
            if (json == null || json.trim().isEmpty()) {
                return result;
            }
            List<Object> rawList = objectMapper.readValue(json, new TypeReference<List<Object>>() {
            });
            for (Object item : rawList) {
                if (item != null && !String.valueOf(item).trim().isEmpty()) {
                    result.add(String.valueOf(item).trim());
                }
            }
            return result;
        } catch (Exception exception) {
            BusinessException.of(400, fieldName + "必须是 JSON 数组");
            return result;
        }
    }

    /**
     * 解析对象数组。
     *
     * @param json JSON 数组文本
     * @param fieldName 字段名
     * @return 对象列表
     */
    private List<Map<String, Object>> parseObjectList(String json, String fieldName) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new ArrayList<Map<String, Object>>();
            }
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {
            });
        } catch (Exception exception) {
            BusinessException.of(400, fieldName + "必须是 JSON 数组");
            return new ArrayList<Map<String, Object>>();
        }
    }

    /**
     * 转换成 JSON 文本。
     *
     * @param value 原始对象
     * @return JSON 文本
     */
    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            BusinessException.of(500, "JSON 序列化失败");
            return "[]";
        }
    }
}
