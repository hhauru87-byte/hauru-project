package com.lzh.mcp.models.mcp.tool;

import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import com.lzh.mcp.models.mcp.pojo.dto.StudioFilePresignReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioResourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioSkillSaveReq;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioFilePresignRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;
import com.lzh.mcp.models.mcp.service.LocalFileStorageService;
import com.lzh.mcp.models.mcp.service.StudioPromptService;
import com.lzh.mcp.models.mcp.service.StudioResourceService;
import com.lzh.mcp.models.mcp.service.StudioSkillService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Prompt、Resource 和 Skill 创作类 MCP 工具。
 *
 * @author lzh
 */
@Component
public class PromptResourceSkillTools {

    @Autowired
    private StudioPromptService studioPromptService;

    @Autowired
    private StudioResourceService studioResourceService;

    @Autowired
    private StudioSkillService studioSkillService;

    @Autowired
    private LocalFileStorageService localFileStorageService;

    /**
     * 创建 MCP Prompt。
     *
     * @param promptName Prompt 名称
     * @param title 展示标题
     * @param description 描述
     * @param argumentsSchema 参数定义 JSON 数组
     * @param templateContent 模板内容
     * @param linkedToolNames 建议工具 JSON 数组
     * @param publishNow 是否立即上线
     * @return 创建结果
     */
    @Tool(name = "create_prompt", description = "创建 MCP Prompt 模板，适合把企业工作流沉淀成 prompts/list 和 prompts/get 可用的模板。")
    public Map<String, Object> createPrompt(
            @ToolParam(description = "Prompt 名称") String promptName,
            @ToolParam(description = "展示标题") String title,
            @ToolParam(description = "Prompt 描述", required = false) String description,
            @ToolParam(description = "参数定义 JSON 数组", required = false) String argumentsSchema,
            @ToolParam(description = "模板内容") String templateContent,
            @ToolParam(description = "建议工具 JSON 数组", required = false) String linkedToolNames,
            @ToolParam(description = "是否立即上线，默认 true", required = false) Boolean publishNow) {
        try {
            StudioPromptSaveReq req = new StudioPromptSaveReq();
            req.setPromptName(promptName);
            req.setTitle(title);
            req.setDescription(description);
            req.setArgumentsSchema(argumentsSchema == null ? "[]" : argumentsSchema);
            req.setTemplateContent(templateContent);
            req.setLinkedToolNames(linkedToolNames == null ? "[]" : linkedToolNames);
            req.setPublishStatus(Boolean.FALSE.equals(publishNow) ? 0 : 1);
            PromptTemplateRes res = studioPromptService.createPrompt(currentUserId(), req);
            return success("Prompt 已创建", res);
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 渲染 MCP Prompt。
     *
     * @param promptName Prompt 名称
     * @param arguments 参数
     * @return 渲染结果
     */
    @Tool(name = "render_prompt", description = "渲染当前 Token 已授权的 MCP Prompt。")
    public Map<String, Object> renderPrompt(
            @ToolParam(description = "Prompt 名称") String promptName,
            @ToolParam(description = "Prompt 参数") Map<String, Object> arguments) {
        try {
            String content = studioPromptService.renderSavedPrompt(promptName, arguments);
            Map<String, Object> result = success("Prompt 渲染完成", null);
            result.put("renderedContent", content);
            return result;
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 创建 Markdown Resource。
     *
     * @param resourceUri Resource URI
     * @param name 名称
     * @param description 描述
     * @param contentText Markdown 正文
     * @param publishNow 是否立即上线
     * @return 创建结果
     */
    @Tool(name = "create_resource", description = "创建 Markdown Resource，后续可通过 resources/list 和 resources/read 读取。")
    public Map<String, Object> createResource(
            @ToolParam(description = "Resource URI，如 bear://docs/homework_rules") String resourceUri,
            @ToolParam(description = "Resource 名称") String name,
            @ToolParam(description = "Resource 描述", required = false) String description,
            @ToolParam(description = "Markdown 正文") String contentText,
            @ToolParam(description = "是否立即上线，默认 true", required = false) Boolean publishNow) {
        try {
            String objectKey = "resources/" + safeName(resourceUri) + "/resource.md";
            localFileStorageService.save(objectKey, new ByteArrayInputStream(contentText.getBytes(StandardCharsets.UTF_8)));

            StudioResourceSaveReq req = new StudioResourceSaveReq();
            req.setResourceUri(resourceUri);
            req.setName(name);
            req.setDescription(description);
            req.setMimeType("text/markdown");
            req.setObjectKey(objectKey);
            req.setFileName("resource.md");
            req.setFileSize((long) contentText.getBytes(StandardCharsets.UTF_8).length);
            req.setPublishStatus(Boolean.FALSE.equals(publishNow) ? 0 : 1);
            ResourceRes res = studioResourceService.createResource(currentUserId(), req);
            return success("Resource 已创建", res);
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 创建 Skill。
     *
     * @param name Skill 名称
     * @param description Skill 描述
     * @param category 分类
     * @param markdownContent SKILL.md 正文
     * @param publishNow 是否立即上线
     * @return 创建结果
     */
    @Tool(name = "create_skill", description = "创建单文件 SKILL.md，后续可通过 get_skill 获取安装内容。")
    public Map<String, Object> createSkill(
            @ToolParam(description = "Skill 名称") String name,
            @ToolParam(description = "Skill 描述", required = false) String description,
            @ToolParam(description = "Skill 分类", required = false) String category,
            @ToolParam(description = "SKILL.md 正文") String markdownContent,
            @ToolParam(description = "是否立即上线，默认 true", required = false) Boolean publishNow) {
        try {
            StudioFilePresignRes presign = studioSkillService.presignUpload(new StudioFilePresignReq());
            localFileStorageService.save(presign.getObjectKey(),
                    new ByteArrayInputStream(markdownContent.getBytes(StandardCharsets.UTF_8)));

            StudioSkillSaveReq req = new StudioSkillSaveReq();
            req.setSkillCode(presign.getSkillCode());
            req.setName(name);
            req.setDescription(description);
            req.setCategory(category);
            req.setObjectKey(presign.getObjectKey());
            req.setFileName("SKILL.md");
            req.setFileSize((long) markdownContent.getBytes(StandardCharsets.UTF_8).length);
            req.setPublishStatus(Boolean.FALSE.equals(publishNow) ? 0 : 1);
            StudioSkillRes res = studioSkillService.createSkill(currentUserId(), req);
            return success("Skill 已创建", res);
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 获取 Skill 安装内容。
     *
     * @param skillCode Skill 编码
     * @return Skill Markdown
     */
    @Tool(name = "get_skill", description = "按 Skill 编码获取 SKILL.md 内容，供 Agent 安装到本地 Skills 目录。")
    public Map<String, Object> getSkill(@ToolParam(description = "Skill 编码") String skillCode) {
        try {
            String markdown = studioSkillService.readSkillMarkdown(skillCode);
            Map<String, Object> result = success("Skill 读取完成", null);
            result.put("skillCode", skillCode);
            result.put("markdown", markdown);
            return result;
        } catch (Exception exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * 获取当前 MCP 用户 ID。
     *
     * @return 当前用户 ID
     */
    private Long currentUserId() {
        McpAuthContext context = McpAuthThreadLocal.get();
        return context == null ? null : context.getUserId();
    }

    /**
     * 构建成功结果。
     *
     * @param message 消息
     * @param data 数据
     * @return 成功结果
     */
    private Map<String, Object> success(String message, Object data) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("success", true);
        result.put("message", message);
        if (data != null) {
            result.put("data", data);
        }
        return result;
    }

    /**
     * 构建失败结果。
     *
     * @param message 失败消息
     * @return 失败结果
     */
    private Map<String, Object> failure(String message) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("success", false);
        result.put("message", message);
        return result;
    }

    /**
     * 生成安全文件夹名称。
     *
     * @param value 原始值
     * @return 安全名称
     */
    private String safeName(String value) {
        return value == null ? "resource" : value.replaceAll("[^A-Za-z0-9_.-]", "_");
    }
}
