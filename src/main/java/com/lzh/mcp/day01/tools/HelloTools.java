package com.lzh.mcp.day01.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class HelloTools {
    /**
     * 返回问候语，用于验证 MCP Tool 的最小调用链路。
     *
     * @param name 用户姓名
     * @return 问候语
     */
    @Tool(name = "hello", description = "返回一段问候语，用于测试 MCP Server 是否可以正常调用。")
    public String hello(@ToolParam(description = "你的名字，例如：张三") String name) {
        return "你好，" + name + "，欢迎来到 MCP 的第一天课程。";
    }
}
