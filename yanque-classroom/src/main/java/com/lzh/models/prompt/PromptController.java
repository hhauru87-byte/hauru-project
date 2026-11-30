package com.lzh.models.prompt;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.models.users.pojo.vo.resvo.PageResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/** 管理端提示词模板、版本与发布回滚 RESTful 接口。 */
@RestController @RequestMapping("/api/promptTemplates")
public class PromptController {
    private final PromptService service;
    public PromptController(PromptService service) { this.service=service; }
    @GetMapping @RequirePermission(PermissionCodes.PROMPT_READ)
    public ApiResponse<PageResult<PromptModels.TemplateVo>> query(@Valid PromptModels.QueryReq req) { return ApiResponse.success(service.query(req)); }
    @GetMapping("/{id}") @RequirePermission(PermissionCodes.PROMPT_READ)
    public ApiResponse<PromptModels.TemplateVo> get(@PathVariable Long id) { return ApiResponse.success(service.get(id)); }
    @PostMapping @RequirePermission(PermissionCodes.PROMPT_WRITE)
    public ApiResponse<Long> create(@Valid @RequestBody PromptModels.CreateReq req) { return ApiResponse.success(service.create(req)); }
    @PutMapping("/{id}") @RequirePermission(PermissionCodes.PROMPT_WRITE)
    public ApiResponse<Void> update(@PathVariable Long id,@Valid @RequestBody PromptModels.UpdateReq req) { service.update(id,req); return ApiResponse.success(); }
    @DeleteMapping("/{id}") @RequirePermission(PermissionCodes.PROMPT_DELETE)
    public ApiResponse<Void> delete(@PathVariable Long id) { service.delete(id); return ApiResponse.success(); }
    @GetMapping("/{id}/versions") @RequirePermission(PermissionCodes.PROMPT_READ)
    public ApiResponse<List<PromptModels.VersionVo>> versions(@PathVariable Long id) { return ApiResponse.success(service.versions(id)); }
    @GetMapping("/{id}/versions/{versionId}") @RequirePermission(PermissionCodes.PROMPT_READ)
    public ApiResponse<PromptModels.VersionVo> version(@PathVariable Long id,@PathVariable Long versionId) { return ApiResponse.success(service.version(id,versionId)); }
    @PostMapping("/{id}/versions") @RequirePermission(PermissionCodes.PROMPT_WRITE)
    public ApiResponse<Long> createVersion(@PathVariable Long id,@Valid @RequestBody PromptModels.VersionCreateReq req) { return ApiResponse.success(service.createVersion(id,req)); }
    /** 发布新版本和回滚旧版本本质相同：切换 active_version_id。 */
    @PutMapping("/{id}/activeVersion") @RequirePermission(PermissionCodes.PROMPT_PUBLISH)
    public ApiResponse<Void> publish(@PathVariable Long id,@Valid @RequestBody PromptModels.PublishReq req) { service.publish(id,req); return ApiResponse.success(); }
    @GetMapping("/active") @RequirePermission(PermissionCodes.PROMPT_READ)
    public ApiResponse<PromptModels.ActivePromptVo> active(@RequestParam String agentCode,@RequestParam String code) {
        return ApiResponse.success(service.active(agentCode,code));
    }
}
