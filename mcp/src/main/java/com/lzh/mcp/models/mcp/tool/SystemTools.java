package com.lzh.mcp.models.mcp.tool;

import com.lzh.mcp.common.threadlocal.McpAuthContext;
import com.lzh.mcp.common.threadlocal.McpAuthThreadLocal;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TimeZone;

/**
 * MCP 系统演示工具。
 *
 * @author lzh
 */
@Component
public class SystemTools {

    /**
     * 返回问候语，用于测试 MCP 工具调用是否正常。
     *
     * @param name 调用方名称
     * @return 问候语
     */
    @Tool(name = "hello", description = "测试 MCP 连接，返回问候语和当前用户。")
    public String hello(@ToolParam(description = "你的名字",required = true) String name) {
        McpAuthContext context = McpAuthThreadLocal.get();
        String username = context == null ? "anonymous" : context.getUsername();
        return "Hello, " + name + ". 当前 MCP 用户: " + username;
    }

    /**
     * 获取服务器当前时间。
     *
     * @param timezone 时区，例如 Asia/Shanghai 或 UTC
     * @return 当前时间信息
     */
    @Tool(name = "current_time", description = "获取当前服务器时间，支持指定时区。")
    public Map<String, Object> currentTime(
            @ToolParam(description = "时区，如 Asia/Shanghai、UTC。默认 Asia/Shanghai", required = false) String timezone) {
        TimeZone timeZone = TimeZone.getTimeZone(timezone == null || timezone.trim().isEmpty() ? "Asia/Shanghai" : timezone);
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        formatter.setTimeZone(timeZone);

        Date now = new Date();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("datetime", formatter.format(now));
        result.put("timezone", timeZone.getID());
        result.put("timestamp", now.getTime());
        return result;
    }

    /**
     * 获取 MCP 服务运行信息。
     *
     * @return 服务运行信息
     */
    @Tool(name = "system_info", description = "获取 MCP 服务运行信息。")
    public Map<String, Object> systemInfo() {
        Runtime runtime = Runtime.getRuntime();
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("serviceName", "mcp-12345");
        result.put("javaVersion", System.getProperty("java.version"));
        result.put("availableProcessors", runtime.availableProcessors());
        result.put("maxMemoryMb", runtime.maxMemory() / 1024 / 1024);
        return result;
    }
}
