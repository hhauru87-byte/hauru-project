package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.StudioFilePresignReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioSkillSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.StudioFilePresignRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;
import com.lzh.mcp.models.mcp.service.StudioSkillService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 创作空间 Skill 接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/share/studio/skills")
public class StudioSkillController {

    @Autowired
    private StudioSkillService studioSkillService;

    /**
     * 查询 Skill 列表。
     *
     * @return Skill 列表
     */
    @GetMapping
    public ApiResponse<List<StudioSkillRes>> listSkills() {
        return ApiResponse.success(studioSkillService.listSkills(currentUserId()));
    }

    /**
     * 创建 Skill。
     *
     * @param req Skill 保存请求
     * @return Skill 响应
     */
    @PostMapping
    public ApiResponse<StudioSkillRes> createSkill(@RequestBody StudioSkillSaveReq req) {
        return ApiResponse.success(studioSkillService.createSkill(currentUserId(), req));
    }

    /**
     * 修改 Skill。
     *
     * @param id Skill ID
     * @param req Skill 保存请求
     * @return Skill 响应
     */
    @PutMapping("/{id}")
    public ApiResponse<StudioSkillRes> updateSkill(@PathVariable Long id, @RequestBody StudioSkillSaveReq req) {
        return ApiResponse.success(studioSkillService.updateSkill(currentUserId(), id, req));
    }

    /**
     * 删除 Skill。
     *
     * @param id Skill ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteSkill(@PathVariable Long id) {
        studioSkillService.deleteSkill(currentUserId(), id);
        return ApiResponse.success();
    }

    /**
     * 获取 Skill 上传地址。
     *
     * @param req 上传请求
     * @return 上传地址
     */
    @PostMapping("/presign-upload")
    public ApiResponse<StudioFilePresignRes> presignUpload(@RequestBody StudioFilePresignReq req) {
        return ApiResponse.success(studioSkillService.presignUpload(req));
    }

    /**
     * 获取 Skill 下载地址。
     *
     * @param id Skill ID
     * @return 下载地址
     */
    @GetMapping("/{id}/presign-download")
    public ApiResponse<StudioFilePresignRes> presignDownload(@PathVariable Long id) {
        return ApiResponse.success(studioSkillService.presignDownload(id));
    }

    /**
     * 公开发布 Skill。
     *
     * @param id Skill ID
     * @return Skill 响应
     */
    @PostMapping("/{id}/publish")
    public ApiResponse<StudioSkillRes> publish(@PathVariable Long id) {
        return ApiResponse.success(studioSkillService.publishSkill(currentUserId(), id, 2));
    }

    /**
     * 不公开发布 Skill。
     *
     * @param id Skill ID
     * @return Skill 响应
     */
    @PostMapping("/{id}/publish-private")
    public ApiResponse<StudioSkillRes> publishPrivate(@PathVariable Long id) {
        return ApiResponse.success(studioSkillService.publishSkill(currentUserId(), id, 1));
    }

    /**
     * 下线 Skill。
     *
     * @param id Skill ID
     * @return Skill 响应
     */
    @PostMapping("/{id}/unpublish")
    public ApiResponse<StudioSkillRes> unpublish(@PathVariable Long id) {
        return ApiResponse.success(studioSkillService.publishSkill(currentUserId(), id, 0));
    }

    /**
     * 获取当前登录用户 ID。
     *
     * @return 当前用户 ID
     */
    private Long currentUserId() {
        return AdminAuthThreadLocal.getCurrentUserId();
    }
}
