package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.common.apires.ApiResponse;
import com.lzh.mcp.common.threadlocal.AdminAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.CommunityLikeReq;
import com.lzh.mcp.models.mcp.pojo.vo.CommunityLikeRes;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;
import com.lzh.mcp.models.mcp.pojo.vo.ToolOptionRes;
import com.lzh.mcp.models.mcp.service.ShareCommunityService;
import com.lzh.mcp.models.mcp.service.StudioResourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分享社区接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/share/community")
public class ShareCommunityController {

    @Autowired
    private ShareCommunityService shareCommunityService;

    @Autowired
    private StudioResourceService studioResourceService;

    /**
     * 查询公开 Skill。
     *
     * @return Skill 列表
     */
    @GetMapping("/skills")
    public ApiResponse<List<StudioSkillRes>> listSkills() {
        return ApiResponse.success(shareCommunityService.listPublicSkills(currentUserId()));
    }

    /**
     * 查询公开动态工具。
     *
     * @return 动态工具列表
     */
    @GetMapping("/tools")
    public ApiResponse<List<DynamicToolRes>> listTools() {
        return ApiResponse.success(shareCommunityService.listPublicTools(currentUserId()));
    }

    /**
     * 查询内置工具。
     *
     * @return 内置工具列表
     */
    @GetMapping("/builtin-tools")
    public ApiResponse<List<ToolOptionRes>> listBuiltinTools() {
        return ApiResponse.success(shareCommunityService.listBuiltinTools(currentUserId()));
    }

    /**
     * 查询公开 Prompt。
     *
     * @return Prompt 列表
     */
    @GetMapping("/prompts")
    public ApiResponse<List<PromptTemplateRes>> listPrompts() {
        return ApiResponse.success(shareCommunityService.listPublicPrompts(currentUserId()));
    }

    /**
     * 查询公开 Resource。
     *
     * @return Resource 列表
     */
    @GetMapping("/resources")
    public ApiResponse<List<ResourceRes>> listResources() {
        return ApiResponse.success(shareCommunityService.listPublicResources(currentUserId()));
    }

    /**
     * 读取公开 Resource 内容。
     *
     * @param id Resource ID
     * @return Resource 正文
     */
    @GetMapping("/resources/{id}/content")
    public ApiResponse<String> readResourceContent(@PathVariable Long id) {
        List<ResourceRes> list = shareCommunityService.listPublicResources(currentUserId());
        for (ResourceRes res : list) {
            if (res.getId() != null && res.getId().equals(id)) {
                return ApiResponse.success(studioResourceService.readResourceText(res.getResourceUri()));
            }
        }
        return ApiResponse.success("");
    }

    /**
     * 查询公开 API。
     *
     * @return API 列表
     */
    @GetMapping("/apis")
    public ApiResponse<List<StudioApiRes>> listApis() {
        return ApiResponse.success(shareCommunityService.listPublicApis(currentUserId()));
    }

    /**
     * 切换点赞状态。
     *
     * @param req 点赞请求
     * @return 点赞响应
     */
    @PostMapping("/likes/toggle")
    public ApiResponse<CommunityLikeRes> toggleLike(@RequestBody CommunityLikeReq req) {
        return ApiResponse.success(shareCommunityService.toggleLike(currentUserId(), req));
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
