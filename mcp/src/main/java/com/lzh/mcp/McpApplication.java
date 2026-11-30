package com.lzh.mcp;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * MCP 课堂项目启动类。
 *
 * @author lzh
 */
@MapperScan(basePackages = {
        "com.lzh.mcp.models.users.mapper",
        "com.lzh.mcp.models.rbac.mapper",
        "com.lzh.mcp.models.mcp.mapper",
        "com.lzh.mcp.models.audit.mapper"
}, annotationClass = Mapper.class)
@SpringBootApplication
public class McpApplication {

    /**
     * 启动后端服务。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(McpApplication.class, args);
    }

}
