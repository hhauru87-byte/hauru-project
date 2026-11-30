package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.common.security.AdminAccessService;
import com.lzh.mcp.models.mcp.constant.McpCapabilityConstant;
import com.lzh.mcp.models.mcp.converter.SkillConverter;
import com.lzh.mcp.models.mcp.mapper.McpCommunityLikeMapper;
import com.lzh.mcp.models.mcp.mapper.McpSkillMapper;
import com.lzh.mcp.models.mcp.pojo.dto.StudioFilePresignReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioSkillSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpSkillEntity;
import com.lzh.mcp.models.mcp.pojo.vo.StudioFilePresignRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;
import com.lzh.mcp.models.mcp.service.LocalFileStorageService;
import com.lzh.mcp.models.mcp.service.StudioSkillService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 创作空间 Skill 业务实现类。
 *
 * @author lzh
 */
@Service
public class StudioSkillServiceImpl implements StudioSkillService {

    @Autowired
    private McpSkillMapper skillMapper;

    @Autowired
    private LocalFileStorageService localFileStorageService;

    @Autowired
    private McpCommunityLikeMapper communityLikeMapper;

    @Autowired
    private AdminAccessService adminAccessService;

    /**
     * 查询创作空间 Skill 列表。
     *
     * @param currentUserId 当前用户 ID
     * @return Skill 列表
     */
    @Override
    public List<StudioSkillRes> listSkills(Long currentUserId) {
        List<McpSkillEntity> entityList = null;
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            entityList = skillMapper.selectAll();
        } else {
            entityList = skillMapper.selectStudioList(currentUserId);
        }
        List<StudioSkillRes> resList = new ArrayList<StudioSkillRes>();
        for (McpSkillEntity entity : entityList) {
            resList.add(SkillConverter.toRes(entity));
        }
        return resList;
    }

    /**
     * 创建 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @param req Skill 保存请求
     * @return Skill 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioSkillRes createSkill(Long currentUserId, StudioSkillSaveReq req) {
        // 1、校验 Skill 保存请求。
        validateSaveReq(req);
        if (skillMapper.selectBySkillCode(req.getSkillCode().trim()) != null) {
            BusinessException.of(400, "Skill 编码已存在，请重新上传");
        }

        // 2、组装 Skill 实体。
        McpSkillEntity entity = SkillConverter.toEntity(req);
        entity.setCreatorId(currentUserId);
        normalizeEntity(entity);

        // 3、保存到 mcp_skill。
        skillMapper.insert(entity);
        return SkillConverter.toRes(entity);
    }

    /**
     * 修改 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @param id Skill ID
     * @param req Skill 保存请求
     * @return Skill 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioSkillRes updateSkill(Long currentUserId, Long id, StudioSkillSaveReq req) {
        // 1、查询旧 Skill 并校验请求。
        McpSkillEntity oldEntity = findOwnSkill(currentUserId, id);
        validateSaveReq(req);
        McpSkillEntity exists = skillMapper.selectBySkillCode(req.getSkillCode().trim());
        if (exists != null && !exists.getId().equals(id)) {
            BusinessException.of(400, "Skill 编码已存在，请重新上传");
        }

        // 2、更新 Skill 内容。
        McpSkillEntity entity = SkillConverter.toEntity(req);
        entity.setId(id);
        entity.setCreatorId(oldEntity.getCreatorId());
        normalizeEntity(entity);

        // 3、写回数据库。
        skillMapper.update(entity);
        return SkillConverter.toRes(skillMapper.selectById(id));
    }

    /**
     * 删除 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @param id Skill ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSkill(Long currentUserId, Long id) {
        McpSkillEntity entity = findOwnSkill(currentUserId, id);
        communityLikeMapper.deleteByTarget(McpCapabilityConstant.LIKE_TARGET_SKILL, entity.getSkillCode());
        skillMapper.deleteById(id);
    }

    /**
     * 创建 Skill 上传地址。
     *
     * @param req 上传请求
     * @return 上传地址响应
     */
    @Override
    public StudioFilePresignRes presignUpload(StudioFilePresignReq req) {
        String skillCode = req == null ? null : req.getSkillCode();
        if (skillCode == null || skillCode.trim().isEmpty()) {
            skillCode = nextSkillCode();
        }
        String fileName = req == null || req.getFileName() == null || req.getFileName().trim().isEmpty()
                ? "SKILL.md" : req.getFileName().trim();
        String objectKey = "skills/" + skillCode + "/" + fileName;
        return buildPresign(objectKey, skillCode);
    }

    /**
     * 创建 Skill 下载地址。
     *
     * @param id Skill ID
     * @return 下载地址响应
     */
    @Override
    public StudioFilePresignRes presignDownload(Long id) {
        McpSkillEntity entity = skillMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "Skill 不存在");
        }
        return buildPresign(entity.getObjectKey(), entity.getSkillCode());
    }

    /**
     * 修改 Skill 发布状态。
     *
     * @param currentUserId 当前用户 ID
     * @param id Skill ID
     * @param publishStatus 发布状态
     * @return Skill 响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudioSkillRes publishSkill(Long currentUserId, Long id, Integer publishStatus) {
        findOwnSkill(currentUserId, id);
        Integer enabled = McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(publishStatus)
                ? McpCapabilityConstant.DISABLED : McpCapabilityConstant.ENABLED;
        skillMapper.updatePublishStatus(id, enabled, publishStatus);
        return SkillConverter.toRes(skillMapper.selectById(id));
    }

    /**
     * 读取 Skill 文件内容。
     *
     * @param skillCode Skill 编码
     * @return Skill Markdown 内容
     */
    @Override
    public String readSkillMarkdown(String skillCode) {
        McpSkillEntity entity = skillMapper.selectEnabledBySkillCode(skillCode);
        if (entity == null) {
            BusinessException.of(404, "Skill 不存在或未上线");
        }
        if (entity.getObjectKey() == null || !localFileStorageService.exists(entity.getObjectKey())) {
            BusinessException.of(404, "Skill 文件不存在");
        }
        return localFileStorageService.readText(entity.getObjectKey());
    }

    /**
     * 查询当前用户自己的 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @param id Skill ID
     * @return Skill 实体
     */
    private McpSkillEntity findOwnSkill(Long currentUserId, Long id) {
        McpSkillEntity entity = skillMapper.selectById(id);
        if (entity == null) {
            BusinessException.of(404, "Skill 不存在");
        }
        if (adminAccessService.isCurrentUserSuperAdmin()) {
            return entity;
        }
        if (currentUserId != null && entity.getCreatorId() != null && !currentUserId.equals(entity.getCreatorId())) {
            BusinessException.of(403, "只能操作自己创建的 Skill");
        }
        return entity;
    }

    /**
     * 校验 Skill 保存请求。
     *
     * @param req Skill 保存请求
     */
    private void validateSaveReq(StudioSkillSaveReq req) {
        if (req == null) {
            BusinessException.of(400, "Skill 请求不能为空");
        }
        if (req.getSkillCode() == null || req.getSkillCode().trim().isEmpty()) {
            BusinessException.of(400, "请先上传 SKILL.md 文件");
        }
        if (req.getName() == null || req.getName().trim().isEmpty()) {
            BusinessException.of(400, "Skill 名称不能为空");
        }
        if (req.getObjectKey() == null || req.getObjectKey().trim().isEmpty()) {
            BusinessException.of(400, "Skill 文件不能为空");
        }
    }

    /**
     * 规范化 Skill 实体。
     *
     * @param entity Skill 实体
     */
    private void normalizeEntity(McpSkillEntity entity) {
        entity.setSkillCode(entity.getSkillCode().trim());
        entity.setName(entity.getName().trim());
        if (entity.getPublishStatus() == null) {
            entity.setPublishStatus(McpCapabilityConstant.PUBLISH_STATUS_DRAFT);
        }
        entity.setIsEnabled(McpCapabilityConstant.PUBLISH_STATUS_DRAFT.equals(entity.getPublishStatus())
                ? McpCapabilityConstant.DISABLED : McpCapabilityConstant.ENABLED);
    }

    /**
     * 生成 Skill 编码。
     *
     * @return Skill 编码
     */
    private String nextSkillCode() {
        long seed = System.currentTimeMillis() % 10000000000L;
        String skillCode = String.format("SKILL%010d", seed);
        while (skillMapper.selectBySkillCode(skillCode) != null) {
            seed++;
            skillCode = String.format("SKILL%010d", seed);
        }
        return skillCode;
    }

    /**
     * 构建本地上传下载地址。
     *
     * @param objectKey 对象 Key
     * @param skillCode Skill 编码
     * @return 地址响应
     */
    private StudioFilePresignRes buildPresign(String objectKey, String skillCode) {
        if (objectKey == null || objectKey.trim().isEmpty()) {
            BusinessException.of(400, "文件尚未上传");
        }
        StudioFilePresignRes res = new StudioFilePresignRes();
        res.setSkillCode(skillCode);
        res.setObjectKey(objectKey);
        res.setUploadUrl("/api/public/storage/upload?objectKey=" + encode(objectKey));
        res.setDownloadUrl("/api/public/storage/download?objectKey=" + encode(objectKey));
        return res;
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
