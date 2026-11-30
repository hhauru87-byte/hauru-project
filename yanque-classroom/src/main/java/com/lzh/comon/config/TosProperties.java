package com.lzh.comon.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 火山引擎 TOS 基础连接配置。
 *
 * <p>AccessKey 和 SecretKey 只在后端读取，绝不能返回给前端。前端只能拿到
 * 有短时效的预签名 URL。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "tos")
public class TosProperties {
    /** TOS 服务端点，例如 tos-cn-shanghai.volces.com。 */
    private String endpoint;
    /** TOS 区域。 */
    private String region;
    /** 访问密钥 ID。 */
    private String accessKey;
    /** 访问密钥 Secret。 */
    private String secretKey;
    /** 对象存储桶名称，对应 application-dev.yml 中的 bucketName。 */
    private String bucketName;
}
