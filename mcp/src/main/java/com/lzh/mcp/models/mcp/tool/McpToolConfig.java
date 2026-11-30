package com.lzh.mcp.models.mcp.tool;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MCP 内置工具注册配置。
 *
 * @author lzh
 */
@Configuration
public class McpToolConfig {

    /**
     * 把 Java 对象中的 @Tool 方法注册到 Spring AI MCP Server。
     *
     * @param systemTools        系统工具对象
     * @param calculatorTools    计算器工具对象
     * @param requestConfigTools API 请求配置创作工具对象
     * @param dynamicStudioTools 动态工具创作工具对象
     * @param promptResourceSkillTools Prompt、Resource 和 Skill 创作工具对象
     * @param dataSourceTools 外部数据源只读查询工具对象
     * @return Spring AI 工具回调提供者
     */
    @Bean
    public ToolCallbackProvider builtinTools(SystemTools systemTools,
                                             CalculatorTools calculatorTools,
                                             RequestConfigTools requestConfigTools,
                                             DynamicStudioTools dynamicStudioTools,
                                             PromptResourceSkillTools promptResourceSkillTools,
                                             DataSourceTools dataSourceTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(systemTools, calculatorTools, requestConfigTools, dynamicStudioTools,
                        promptResourceSkillTools, dataSourceTools)
                .build();
    }
}
