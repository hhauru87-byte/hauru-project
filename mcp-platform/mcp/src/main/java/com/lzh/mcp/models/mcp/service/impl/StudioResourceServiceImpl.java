package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.models.mcp.constant.McpCapabilityConstant;
import com.lzh.mcp.models.mcp.converter.ResourceConverter;
import com.lzh.mcp.models.mcp.mapper.McpCommunityLikeMapper;
import com.lzh.mcp.models.mcp.mapper.McpResourceMapper;
import com.lzh.mcp.models.mcp.mapper.McpUserResourceSelectionMapper;
import com.lzh.mcp.models.mcp.pojo.dto.StudioFilePresignReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioResourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioFilePresignRes;
import com.lzh.mcp.models.mcp.service.LocalFileStorageService;
import com.lzh.mcp.models.mcp.service.StudioResourceService;
import com.lzh.mcp.models.rbac.mapper.McpRoleResourceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 创作空间 Resource 业务实现类。
 *
 * @author lzh
 */
@Service
public class StudioResourceServiceImpl implements StudioResourceService {

    @Autowired
    private McpResourceMapper resourceMapper;

    @Autowired
    private LocalFileStorageService localFileStorageService;

    @Autowired
    private McpRoleResourceMapper roleResourceMapper;

    @Autowired
    private McpUserResourceSelectionMapper resourceSelectionMapper;

    @Autowired
    private McpCommunityLikeMapper communityLikeMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询创作空间 Resource 列表。
     *
     * @param currentUserId 当前用户 ID
     * @return Resource 列表
     */
    @Override
    public List<ResourceRes> listResources(Long currentUserId) {
        List<McpResourceEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = resourceMapper.selectAll();
        } else {
            entityList = resourceMapper.selectStudioList(currentUserId);
        }
        List<ResourceRes> resList = new ArrayList<ResourceRes>();
        for (McpResourceEntity entity : entityList) {
            resList.add(ResourceConverter.toRes(entity));
        }
        return resList;
    }

    /**
     * 创建 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @param req Resource 保存请求
     * @return Resource 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResourceRes createResource(Long currentUserId, StudioResourceSaveReq req) {
        // 1、校验 Resource 保存请求。
        validateSaveReq(req);
        if (resourceMapper.selectByResourceUri(req.getResourceUri().trim()) != null) {
            BusinessException.of(400, "Resource URI 已存在，请换一个");
        }

        // 2、组装 Resource 实体。
        McpResourceEntity entity = ResourceConverter.toEntity(req);
        entity.setCreatorId(currentUserId);
        normalizeEntity(entity);
        fillContentText(entity);

        // 3、保存到 mcp_resource。
        resourceMapper.insert(entity);
        return ResourceConverter.toRes(entity);
    }

    /**
     * 修改 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @param id Resource ID
     * @param req Resource 保存请求
     * @return Resource 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResourceRes updateResource(Long currentUserId, Long id, StudioResourceSaveReq req) {
        // 1、查询旧 Resource 并校验请求。
        McpResourceEntity oldEntity = findOwnResource(currentUserId, id);
        validateSaveReq(req);
        McpResourceEntity exists = resourceMapper.selectByResourceUri(req.getResourceUri().trim());
        if (exists != null && !exists.getId().equals(id)) {
            BusinessException.of(400, "Resource URI 已存在，请换一个");
        }

        // 2、更新 Resource 内容。
        McpResourceEntity entity = ResourceConverter.toEntity(req);
        entity.setId(id);
        entity.setCreatorId(oldEntity.getCreatorId());
        normalizeEntity(entity);
        fillContentText(entity);

        // 3、写回数据库。
        resourceMapper.update(entity);
        return ResourceConverter.toRes(resourceMapper.selectById(id));
    }

    /**
     * 删除 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @param id Resource ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteResource(Long currentUserId, Long id) {
        McpResourceEntity entity = findOwnResource(currentUserId, id);
        roleResourceMapper.deleteByResourceUri(entity.getResourceUri());
        resourceSelectionMapper.deleteByResourceUri(entity.getResourceUri());
        communityLikeMapper.deleteByTarget(McpCapabilityConstant.LIKE_TARGET_RESOURCE, entity.getResourceUri());
        resourceMapper.deleteById(id);
    }

    /**
     * 创建 Resource 上传地址。
     *
     * @param req 上传请求
     * @return 上传地址响应
     */
    @Override
    public StudioFilePresignRes presignUpload(StudioFilePresignReq req) {
        if (req == null || req.getResourceUri() == null || req.getResourceUri().trim().isEmpty()) {
            BusinessException.of(400, "Resource URI 不能为空");
        }
        String fileName = req.getFileName() == null || req.getFileName().trim().isEmpty() ? "resource.md" : req.getFileName().trim();
        String objectKey = "resources/" + safeName(req.getResourceUri()) + "/" + fileName;
        return buildUploadPresign(objectKey, null, req.getResourceUri());
    }

    /**
     * 创建 Resource 下载地址。
     *
     * @param id Resource ID
     * @return 下载地址响应
     */
    @Override
    public StudioFilePresignRes presignDownload(Long id) {
        McpResourceEntity entity = resourceMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "Resource 不存在");
        }
        return buildDownloadPresign(entity.getObjectKey(), null, entity.getResourceUri());
    }

    /**
     * 修改 Resource 发布状态。
     *
     * @param currentUserId 当前用户 ID
     * @param id Resource ID
     * @param publishStatus 发布状态
     * @return Resource 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResourceRes publishResource(Long currentUserId, Long id, Integer publishStatus) {
        findOwnResource(currentUserId, id);
        Integer enabled = McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(publishStatus)
                ? McpCapabilityConstant.DISABLED : McpCapabilityConstant.ENABLED;
        resourceMapper.updatePublishStatus(id, enabled, publishStatus);
        return ResourceConverter.toRes(resourceMapper.selectById(id));
    }

    /**
     * 读取 Resource 正文。
     *
     * @param resourceUri Resource URI
     * @return Resource 正文
     */
    @Override
    public String readResourceText(String resourceUri) {
        McpResourceEntity entity = resourceMapper.selectEnabledByResourceUri(resourceUri);
        if (entity == null) {
            BusinessException.of(404, "Resource 不存在或未上线");
        }
        if (entity.getContentText() != null && !entity.getContentText().trim().isEmpty()) {
            return entity.getContentText();
        }
        if (entity.getObjectKey() != null && localFileStorageService.exists(entity.getObjectKey())) {
            return localFileStorageService.readText(entity.getObjectKey());
        }
        return "";
    }

    /**
     * 把文件正文同步到 Resource 实体。
     *
     * @param entity Resource 实体
     */
    private void fillContentText(McpResourceEntity entity) {
        if (entity.getObjectKey() != null && localFileStorageService.exists(entity.getObjectKey())) {
            entity.setContentText(localFileStorageService.readText(entity.getObjectKey()));
        }
    }

    /**
     * 查询当前用户自己的 Resource。
     *
     * @param currentUserId 当前用户 ID
     * @param id Resource ID
     * @return Resource 实体
     */
    private McpResourceEntity findOwnResource(Long currentUserId, Long id) {
        McpResourceEntity entity = resourceMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "Resource 不存在");
        }
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            return entity;
        }
        if (currentUserId != null && entity.getCreatorId() != null && !currentUserId.equals(entity.getCreatorId())) {
            BusinessException.of(403, "只能操作自己创建的 Resource");
        }
        return entity;
    }

    /**
     * 校验 Resource 保存请求。
     *
     * @param req Resource 保存请求
     */
    private void validateSaveReq(StudioResourceSaveReq req) {
        if (req == null) {
            BusinessException.of(400, "Resource 请求不能为空");
        }
        if (req.getResourceUri() == null || req.getResourceUri().trim().isEmpty()) {
            BusinessException.of(400, "Resource URI 不能为空");
        }
        if (req.getName() == null || req.getName().trim().isEmpty()) {
            BusinessException.of(400, "Resource 名称不能为空");
        }
    }

    /**
     * 规范化 Resource 实体。
     *
     * @param entity Resource 实体
     */
    private void normalizeEntity(McpResourceEntity entity) {
        entity.setResourceUri(entity.getResourceUri().trim());
        entity.setName(entity.getName().trim());
        entity.setMimeType(entity.getMimeType() == null || entity.getMimeType().trim().isEmpty() ? "text/markdown" : entity.getMimeType().trim());
        if (entity.getPublishStatus() == null) {
            entity.setPublishStatus(McpCapabilityConstant.PUBLISH_STATUS_DRAFT);
        }
        entity.setIsEnabled(McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(entity.getPublishStatus())
                ? McpCapabilityConstant.DISABLED : McpCapabilityConstant.ENABLED);
    }

    /**
     * 构建上传地址响应。
     *
     * @param objectKey 对象 Key
     * @param skillCode Skill 编码
     * @param resourceUri Resource URI
     * @return 上传地址响应
     */
    private StudioFilePresignRes buildUploadPresign(String objectKey, String skillCode, String resourceUri) {
        StudioFilePresignRes res = new StudioFilePresignRes();
        res.setObjectKey(objectKey);
        res.setSkillCode(skillCode);
        res.setResourceUri(resourceUri);
        res.setUploadUrl("/api/public/storage/upload?objectKey=" + encode(objectKey));
        res.setDownloadUrl("/api/public/storage/download?objectKey=" + encode(objectKey));
        return res;
    }

    /**
     * 构建下载地址响应。
     *
     * @param objectKey 对象 Key
     * @param skillCode Skill 编码
     * @param resourceUri Resource URI
     * @return 下载地址响应
     */
    private StudioFilePresignRes buildDownloadPresign(String objectKey, String skillCode, String resourceUri) {
        if (objectKey == null || objectKey.trim().isEmpty()) {
            BusinessException.of(400, "文件尚未上传");
        }
        return buildUploadPresign(objectKey, skillCode, resourceUri);
    }

    /**
     * 生成安全文件夹名称。
     *
     * @param value 原始值
     * @return 安全名称
     */
    private String safeName(String value) {
        return value.replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    /**
     * URL 编码。
     *
     * @param value 原始值
     * @return 编码后文本
     */
    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
