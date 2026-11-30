package com.lzh.mcp.day01.config;

import com.lzh.mcp.day01.tools.CalculatorTools;
import com.lzh.mcp.day01.tools.HelloTools;
import com.lzh.mcp.day01.tools.SystemTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class McpToolConfig {


    /**
     * 注程需要的内置工具。
     *
     * @param systemTools     系统演示工具
     * @param calculatorTools 计算器工具
     * @param helloTools      问候工具
     * @return Spring AI MCP 工具回调提供者
     */
    @Bean(name="toolCallbackProvider")
    public ToolCallbackProvider registTools(SystemTools systemTools,
                                             CalculatorTools calculatorTools,
                                             HelloTools helloTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(systemTools, calculatorTools, helloTools)
                .build();
    }
}
