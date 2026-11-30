# hauru-project

普通仓库，当前包含一个用于学习和验证工具调用的 Java MCP Server 示例。

## 技术栈

- Java 17
- Maven
- Spring Boot 3.3.0
- Spring AI 1.1.0
- Streamable HTTP MCP

## 工具

| 名称 | 功能 |
| --- | --- |
| `hello` | 输入姓名，返回问候语 |
| `calculate` | 使用 BigDecimal 执行 add、subtract、multiply、divide；拒绝除零 |
| `system_info` | 返回服务名称、Java 版本、处理器数量和最大内存 |

## 运行

安装 JDK 17 和 Maven，并确保 Maven 可访问所需依赖仓库，然后执行：

```shell
mvn clean package
java -jar target/day01-mcp-server.jar
```

也可以使用 `mvn spring-boot:run`。

默认端口为 `8091`，MCP 地址为 `http://localhost:8091/mcp`。使用支持 Streamable HTTP 的 MCP 客户端连接；它是 MCP 协议入口，并非普通网页。

## 代码结构

- `Day01McpApplication`：启动入口。
- `config/McpToolConfig`：通过 MethodToolCallbackProvider 注册工具。
- `tools/`：三个演示工具。
- `src/main/resources/application.yml`：端口和 MCP 配置。

当前是基础演示项目，未实现业务认证、数据库或完整业务 Agent。对外部署前需要根据实际需求补齐访问控制。

## 验证记录

本次上传前已检查上传文件内容。离线打包因本机 Maven 缺少依赖而未完成，尚未验证服务启动或 MCP 端到端调用。
