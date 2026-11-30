package com.lzh.mcp.day01.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;


@Component
public class SystemTools {

    /**
     * 获取当前 MCP Server 的基础运行信息。
     *
     * @return 服务名称、Java 版本、处理器数量和最大内存
     */
    @Tool(name = "system_info", description = "查看当前 MCP Server 的基础运行信息。")
    public Map<String, Object> systemInfo() {
        Runtime runtime = Runtime.getRuntime();

        // 只返回课堂演示需要的公开运行信息，不返回环境变量、数据库密码等敏感内容。
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("serviceName", "day01-mcp-server");
        result.put("javaVersion", System.getProperty("java.version"));
        result.put("availableProcessors", runtime.availableProcessors());
        result.put("maxMemoryMB", runtime.maxMemory() / 1024 / 1024);
        return result;
    }

}
