package com.lzh.mcp.models.mcp.converter;

import com.lzh.mcp.models.mcp.pojo.dto.StudioApiSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioPromptSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioResourceSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioSkillSaveReq;
import com.lzh.mcp.models.mcp.pojo.dto.StudioToolSaveReq;
import com.lzh.mcp.models.mcp.pojo.entity.McpDynamicToolEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpPromptTemplateEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpResourceEntity;
import com.lzh.mcp.models.mcp.pojo.entity.McpSkillEntity;
import com.lzh.mcp.models.mcp.pojo.vo.DynamicToolRes;
import com.lzh.mcp.models.mcp.pojo.vo.PromptTemplateRes;
import com.lzh.mcp.models.mcp.pojo.vo.ResourceRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioApiRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioSkillRes;
import com.lzh.mcp.models.mcp.pojo.vo.StudioToolRes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * MCP 能力对象转换回归测试。
 *
 * @author lzh
 */
class McpCapabilityConverterTest {

    /**
     * 校验 Skill 请求、实体和响应之间的关键字段保持一致。
     */
    @Test
    void shouldConvertSkillFields() {
        StudioSkillSaveReq req = new StudioSkillSaveReq();
        req.setSkillCode("SKILL001");
        req.setName("课程推荐规则");
        req.setDescription("根据学习阶段推荐课程");
        req.setCategory("教学");
        req.setObjectKey("skills/SKILL001/SKILL.md");
        req.setFileName("SKILL.md");
        req.setFileSize(1024L);
        req.setEnabled(1);
        req.setPublishStatus(2);

        McpSkillEntity entity = SkillConverter.toEntity(req);
        Assertions.assertEquals(req.getSkillCode(), entity.getSkillCode());
        Assertions.assertEquals(req.getName(), entity.getName());
        Assertions.assertEquals(req.getObjectKey(), entity.getObjectKey());
        Assertions.assertEquals(req.getEnabled(), entity.getIsEnabled());

        entity.setId(11L);
        entity.setCreatorId(10001L);
        StudioSkillRes res = SkillConverter.toRes(entity);
        Assertions.assertEquals(entity.getId(), res.getId());
        Assertions.assertEquals(entity.getName(), res.getName());
        Assertions.assertEquals(entity.getIsEnabled(), res.getEnabled());
        Assertions.assertEquals(entity.getIsEnabled(), res.getIsEnabled());
        Assertions.assertEquals(entity.getCreatorId(), res.getCreatorId());
    }

    /**
     * 校验 Resource 的名称和内容类型兼容字段保持一致。
     */
    @Test
    void shouldConvertResourceCompatibilityFields() {
        StudioResourceSaveReq req = new StudioResourceSaveReq();
        req.setResourceUri("bear://course/rule");
        req.setName("课程规则");
        req.setMimeType("text/markdown");
        req.setEnabled(1);

        McpResourceEntity entity = ResourceConverter.toEntity(req);
        Assertions.assertEquals(req.getResourceUri(), entity.getResourceUri());
        Assertions.assertEquals(req.getName(), entity.getName());
        Assertions.assertEquals(req.getMimeType(), entity.getMimeType());

        ResourceRes res = ResourceConverter.toRes(entity);
        Assertions.assertEquals(entity.getName(), res.getResourceName());
        Assertions.assertEquals(entity.getName(), res.getName());
        Assertions.assertEquals(entity.getMimeType(), res.getContentType());
        Assertions.assertEquals(entity.getMimeType(), res.getMimeType());
        Assertions.assertEquals(entity.getIsEnabled(), res.getEnabled());
        Assertions.assertEquals(entity.getIsEnabled(), res.getIsEnabled());
    }

    /**
     * 校验 Prompt 请求和前端响应字段保持一致。
     */
    @Test
    void shouldConvertPromptFields() {
        StudioPromptSaveReq req = new StudioPromptSaveReq();
        req.setPromptName("course_recommend");
        req.setTitle("课程推荐");
        req.setDescription("生成课程推荐内容");
        req.setArgumentsSchema("[]");
        req.setTemplateContent("请推荐 {{keyword}} 课程");
        req.setLinkedToolNames("[\"query_course\"]");
        req.setEnabled(1);
        req.setPublishStatus(2);

        McpPromptTemplateEntity entity = PromptTemplateConverter.toEntity(req);
        Assertions.assertEquals(req.getPromptName(), entity.getPromptName());
        Assertions.assertEquals(req.getTemplateContent(), entity.getTemplateContent());
        Assertions.assertEquals(req.getLinkedToolNames(), entity.getLinkedToolNames());

        PromptTemplateRes res = PromptTemplateConverter.toRes(entity);
        Assertions.assertEquals(entity.getPromptName(), res.getPromptName());
        Assertions.assertEquals(entity.getArgumentsSchema(), res.getArgumentsSchema());
        Assertions.assertEquals(entity.getIsEnabled(), res.getEnabled());
        Assertions.assertEquals(entity.getIsEnabled(), res.getIsEnabled());
    }

    /**
     * 校验 API 请求配置的执行参数和展示字段保持一致。
     */
    @Test
    void shouldConvertApiFields() {
        StudioApiSaveReq req = new StudioApiSaveReq();
        req.setRequestId("API0001");
        req.setConfigKey("course_list");
        req.setName("查询课程");
        req.setType("HTTP");
        req.setMethod("GET");
        req.setUrl("http://localhost:8091/mock/courses");
        req.setHeaders("{}");
        req.setBodyTemplate("");
        req.setParamsDefault("{}");
        req.setConnectTimeoutMs(5000);
        req.setReadTimeoutMs(15000);
        req.setServiceName("courseService");
        req.setMethodName("listCourses");
        req.setArgsSchema("{}");
        req.setIsEnabled(1);
        req.setRateLimitPerMinute(60);
        req.setPublishStatus(2);
        req.setDescription("查询课程列表");
        req.setCategory("教学");

        McpRequestConfigEntity entity = RequestConfigConverter.toEntity(req);
        Assertions.assertEquals(req.getConfigKey(), entity.getConfigKey());
        Assertions.assertEquals(req.getUrl(), entity.getUrl());
        Assertions.assertEquals(req.getHeaders(), entity.getHeaders());
        Assertions.assertEquals(req.getArgsSchema(), entity.getArgsSchema());

        StudioApiRes res = RequestConfigConverter.toRes(entity);
        Assertions.assertEquals(entity.getRequestId(), res.getRequestId());
        Assertions.assertEquals(entity.getServiceName(), res.getServiceName());
        Assertions.assertEquals(entity.getMethodName(), res.getMethodName());
        Assertions.assertEquals(entity.getRateLimitPerMinute(), res.getRateLimitPerMinute());

        StudioApiRes communityRes = RequestConfigConverter.toCommunityRes(entity);
        Assertions.assertNull(communityRes.getServiceName());
        Assertions.assertNull(communityRes.getMethodName());
        Assertions.assertNull(communityRes.getArgsSchema());
    }

    /**
     * 校验动态工具的创作空间响应和社区响应各自保留原有字段。
     */
    @Test
    void shouldConvertDynamicToolFields() {
        StudioToolSaveReq req = new StudioToolSaveReq();
        req.setToolName("query_course");
        req.setToolDescription("查询课程列表");
        req.setInputSchema("{}");
        req.setGroovyScript("return params");
        req.setLinkedRequestKeys("[\"course_list\"]");
        req.setLinkedDataSourceIds("[]");
        req.setEnabled(1);
        req.setPublishStatus(2);

        McpDynamicToolEntity entity = DynamicToolConverter.toEntity(req);
        Assertions.assertEquals(req.getToolName(), entity.getToolName());
        Assertions.assertEquals(req.getGroovyScript(), entity.getGroovyScript());
        Assertions.assertEquals(req.getLinkedRequestKeys(), entity.getLinkedRequestKeys());

        entity.setId(21L);
        entity.setCreatorId(10001L);
        StudioToolRes studioRes = DynamicToolConverter.toStudioRes(entity);
        Assertions.assertEquals(entity.getToolDescription(), studioRes.getToolDescription());
        Assertions.assertEquals(entity.getIsEnabled(), studioRes.getEnabled());
        Assertions.assertEquals(entity.getCreatorId(), studioRes.getCreatorId());

        DynamicToolRes communityRes = DynamicToolConverter.toCommunityRes(entity);
        Assertions.assertEquals(entity.getToolName(), communityRes.getToolName());
        Assertions.assertEquals(entity.getIsEnabled(), communityRes.getEnabled());
        Assertions.assertEquals(entity.getIsEnabled(), communityRes.getIsEnabled());
        Assertions.assertNull(communityRes.getCreatorId());
    }
}
