package com.lzh.mcp.models.mcp.service;

import com.lzh.mcp.models.mcp.pojo.dto.StudioFilePresignReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioSkillSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.StudioFilePresignRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;

import java.util.List;

/**
 * 创作空间 Skill 业务接口。
 *
 * @author lzh
 */
public interface StudioSkillService {

    /**
     * 查询创作空间 Skill 列表。
     *
     * @param currentUserId 当前用户 ID
     * @return Skill 列表
     */
    List<StudioSkillRes> listSkills(Long currentUserId);

    /**
     * 创建 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @param req Skill 保存请求
     * @return Skill 响应
     */
    StudioSkillRes createSkill(Long currentUserId, StudioSkillSaveReq req);

    /**
     * 修改 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @param id Skill ID
     * @param req Skill 保存请求
     * @return Skill 响应
     */
    StudioSkillRes updateSkill(Long currentUserId, Long id, StudioSkillSaveReq req);

    /**
     * 删除 Skill。
     *
     * @param currentUserId 当前用户 ID
     * @param id Skill ID
     */
    void deleteSkill(Long currentUserId, Long id);

    /**
     * 创建 Skill 上传地址。
     *
     * @param req 上传请求
     * @return 上传地址响应
     */
    StudioFilePresignRes presignUpload(StudioFilePresignReq req);

    /**
     * 创建 Skill 下载地址。
     *
     * @param id Skill ID
     * @return 下载地址响应
     */
    StudioFilePresignRes presignDownload(Long id);

    /**
     * 修改 Skill 发布状态。
     *
     * @param currentUserId 当前用户 ID
     * @param id Skill ID
     * @param publishStatus 发布状态
     * @return Skill 响应
     */
    StudioSkillRes publishSkill(Long currentUserId, Long id, Integer publishStatus);

    /**
     * 读取 Skill 文件内容。
     *
     * @param skillCode Skill 编码
     * @return Skill Markdown 内容
     */
    String readSkillMarkdown(String skillCode);
}
