package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.models.mcp.constant.McpCapabilityConstant;
import com.lzh.mcp.models.mcp.converter.DynamicToolConverter;
import com.lzh.mcp.models.mcp.converter.PromptTemplateConverter;
import com.lzh.mcp.models.mcp.converter.RequestConfigConverter;
import com.lzh.mcp.models.mcp.converter.ResourceConverter;
import com.lzh.mcp.models.mcp.converter.SkillConverter;
import com.lzh.mcp.models.mcp.mapper.McpCommunityLikeMapper;
import com.lzh.mcp.models.mcp.mapper.McpDynamicToolMapper;
import com.lzh.mcp.models.mcp.mapper.McpPromptTemplateMapper;
import com.lzh.mcp.models.mcp.mapper.McpRequestConfigMapper;
import com.lzh.mcp.models.mcp.mapper.McpResourceMapper;
import com.lzh.mcp.models.mcp.mapper.McpSkillMapper;
import com.lzh.mcp.models.mcp.pojo.dto.CommunityLikeReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpSkillEntity;
import com.lzh.mcp.models.mcp.pojo.vo.CommunityLikeRes;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;
import com.lzh.mcp.models.mcp.service.McpCatalogService;
import com.lzh.mcp.models.mcp.service.ShareCommunityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 分享社区业务实现类。
 *
 * @author lzh
 */
@Service
public class ShareCommunityServiceImpl implements ShareCommunityService {

    @Autowired
    private McpSkillMapper skillMapper;

    @Autowired
    private McpDynamicToolMapper dynamicToolMapper;

    @Autowired
    private McpPromptTemplateMapper promptTemplateMapper;

    @Autowired
    private McpResourceMapper resourceMapper;

    @Autowired
    private McpRequestConfigMapper requestConfigMapper;

    @Autowired
    private McpCommunityLikeMapper communityLikeMapper;

    @Autowired
    private McpCatalogService catalogService;

    /**
     * 查询公开 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @return Skill 列表
     */
    @Override
    public List<StudioSkillRes> listPublicSkills(Long currentUserId) {
        List<McpSkillEntity> entityList = skillMapper.selectPublicList();
        List<StudioSkillRes> resList = new ArrayList<StudioSkillRes>();
        for (McpSkillEntity entity : entityList) {
            StudioSkillRes res = SkillConverter.toRes(entity);
            fillLike(currentUserId, McpCapabilityConstant.LIKE_TARGET_SKILL, entity.getSkillCode(), res);
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询公开动态工具。
     *
     * @param currentUserId 当前用户 ID
     * @return 动态工具列表
     */
    @Override
    public List<DynamicToolRes> listPublicTools(Long currentUserId) {
        List<McpDynamicToolEntity> entityList = dynamicToolMapper.selectPublicList();
        List<DynamicToolRes> resList = new ArrayList<DynamicToolRes>();
        for (McpDynamicToolEntity entity : entityList) {
            DynamicToolRes res = DynamicToolConverter.toCommunityRes(entity);
            fillLike(currentUserId, McpCapabilityConstant.LIKE_TARGET_DYNAMIC_TOOL,
                    String.valueOf(entity.getId()), res);
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询内置工具。
     *
     * @param currentUserId 当前用户 ID
     * @return 内置工具列表
     */
    @Override
    public List<ToolOptionRes> listBuiltinTools(Long currentUserId) {
        List<ToolOptionRes> list = catalogService.listBuiltinTools();
        for (ToolOptionRes res : list) {
            fillLike(currentUserId, McpCapabilityConstant.LIKE_TARGET_BUILTIN_TOOL,
                    res.getToolName(), res);
        }
        return list;
    }

    /**
     * 查询公开 Prompt。
     *
     * @param currentUserId 当前用户 ID
     * @return Prompt 列表
     */
    @Override
    public List<PromptTemplateRes> listPublicPrompts(Long currentUserId) {
        List<McpPromptTemplateEntity> entityList = promptTemplateMapper.selectPublicList();
        List<PromptTemplateRes> resList = new ArrayList<PromptTemplateRes>();
        for (McpPromptTemplateEntity entity : entityList) {
            PromptTemplateRes res = PromptTemplateConverter.toRes(entity);
            fillLike(currentUserId, McpCapabilityConstant.LIKE_TARGET_PROMPT,
                    entity.getPromptName(), res);
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询公开 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @return Resource 列表
     */
    @Override
    public List<ResourceRes> listPublicResources(Long currentUserId) {
        List<McpResourceEntity> entityList = resourceMapper.selectPublicList();
        List<ResourceRes> resList = new ArrayList<ResourceRes>();
        for (McpResourceEntity entity : entityList) {
            ResourceRes res = ResourceConverter.toRes(entity);
            fillLike(currentUserId, McpCapabilityConstant.LIKE_TARGET_RESOURCE,
                    entity.getResourceUri(), res);
            resList.add(res);
        }
        return resList;
    }

    /**
     * 查询公开 API。
     *
     * @param currentUserId 当前用户 ID
     * @return API 列表
     */
    @Override
    public List<StudioApiRes> listPublicApis(Long currentUserId) {
        List<McpRequestConfigEntity> entityList = requestConfigMapper.selectPublicList();
        List<StudioApiRes> resList = new ArrayList<StudioApiRes>();
        for (McpRequestConfigEntity entity : entityList) {
            StudioApiRes res = RequestConfigConverter.toCommunityRes(entity);
            fillLike(currentUserId, McpCapabilityConstant.LIKE_TARGET_API,
                    String.valueOf(entity.getId()), res);
            resList.add(res);
        }
        return resList;
    }

    /**
     * 切换点赞状态。
     *
     * @param currentUserId 当前用户 ID
     * @param req 点赞请求
     * @return 点赞响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommunityLikeRes toggleLike(Long currentUserId, CommunityLikeReq req) {
        if (currentUserId == null) {
            BusinessException.of(401, "请先登录");
        }
        if (req == null || req.getTargetType() == null || req.getTargetKey() == null) {
            BusinessException.of(400, "点赞对象不能为空");
        }

        // 1、判断当前用户是否已经点赞。
        String targetType = req.getTargetType().trim();
        String targetKey = req.getTargetKey().trim();
        Integer oldCount = communityLikeMapper.countUserLike(currentUserId, targetType, targetKey);

        // 2、已点赞则取消，未点赞则新增。
        boolean liked;
        if (oldCount != null && oldCount > 0) {
            communityLikeMapper.delete(currentUserId, targetType, targetKey);
            liked = false;
        } else {
            communityLikeMapper.insert(currentUserId, targetType, targetKey);
            liked = true;
        }

        // 3、返回最新点赞状态。
        CommunityLikeRes res = new CommunityLikeRes();
        res.setTargetType(targetType);
        res.setTargetKey(targetKey);
        res.setLiked(liked);
        res.setLikeCount(countLike(targetType, targetKey));
        return res;
    }

    /**
     * 填充 Skill 点赞字段。
     *
     * @param userId 用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @param res Skill 响应
     */
    private void fillLike(Long userId, String targetType, String targetKey, StudioSkillRes res) {
        res.setLikeTargetType(targetType);
        res.setLikeTargetKey(targetKey);
        res.setLikeCount(countLike(targetType, targetKey));
        res.setLiked(isLiked(userId, targetType, targetKey));
    }

    /**
     * 填充动态工具点赞字段。
     *
     * @param userId 用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @param res 动态工具响应
     */
    private void fillLike(Long userId, String targetType, String targetKey, DynamicToolRes res) {
        res.setLikeTargetType(targetType);
        res.setLikeTargetKey(targetKey);
        res.setLikeCount(countLike(targetType, targetKey));
        res.setLiked(isLiked(userId, targetType, targetKey));
    }

    /**
     * 填充内置工具点赞字段。
     *
     * @param userId 用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @param res 内置工具响应
     */
    private void fillLike(Long userId, String targetType, String targetKey, ToolOptionRes res) {
        res.setLikeTargetType(targetType);
        res.setLikeTargetKey(targetKey);
        res.setLikeCount(countLike(targetType, targetKey));
        res.setLiked(isLiked(userId, targetType, targetKey));
    }

    /**
     * 填充 Prompt 点赞字段。
     *
     * @param userId 用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @param res Prompt 响应
     */
    private void fillLike(Long userId, String targetType, String targetKey, PromptTemplateRes res) {
        res.setLikeTargetType(targetType);
        res.setLikeTargetKey(targetKey);
        res.setLikeCount(countLike(targetType, targetKey));
        res.setLiked(isLiked(userId, targetType, targetKey));
    }

    /**
     * 填充 Resource 点赞字段。
     *
     * @param userId 用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @param res Resource 响应
     */
    private void fillLike(Long userId, String targetType, String targetKey, ResourceRes res) {
        res.setLikeTargetType(targetType);
        res.setLikeTargetKey(targetKey);
        res.setLikeCount(countLike(targetType, targetKey));
        res.setLiked(isLiked(userId, targetType, targetKey));
    }

    /**
     * 填充 API 点赞字段。
     *
     * @param userId 用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @param res API 响应
     */
    private void fillLike(Long userId, String targetType, String targetKey, StudioApiRes res) {
        res.setLikeTargetType(targetType);
        res.setLikeTargetKey(targetKey);
        res.setLikeCount(countLike(targetType, targetKey));
        res.setLiked(isLiked(userId, targetType, targetKey));
    }

    /**
     * 统计点赞数量。
     *
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @return 点赞数量
     */
    private Integer countLike(String targetType, String targetKey) {
        Integer count = communityLikeMapper.countTargetLike(targetType, targetKey);
        return count == null ? 0 : count;
    }

    /**
     * 判断当前用户是否点赞。
     *
     * @param userId 用户 ID
     * @param targetType 点赞对象类型
     * @param targetKey 点赞对象键
     * @return 是否点赞
     */
    private Boolean isLiked(Long userId, String targetType, String targetKey) {
        if (userId == null) {
            return false;
        }
        Integer count = communityLikeMapper.countUserLike(userId, targetType, targetKey);
        return count != null && count > 0;
    }
}
