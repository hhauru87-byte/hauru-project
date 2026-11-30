package com.lzh.models.aichat;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Python AI 服务连接配置。
 *
 * <p>这里只保存服务地址和超时时间，不保存或输出大模型 API Key。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai-chat")
public class AiChatPythonProperties {
    private String pythonBaseUrl;
    /** Python 调用 Java 内部工具接口时必须携带的共享令牌。生产环境应由环境变量覆盖。 */
    private String internalToken;
    private int connectTimeoutSeconds = 5;
    private int requestTimeoutSeconds = 180;
}
