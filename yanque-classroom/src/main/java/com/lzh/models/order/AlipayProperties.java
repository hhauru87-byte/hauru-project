package com.lzh.models.order;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 支付宝沙箱配置映射；密钥内容禁止写入日志。 */
@Data
@Component
@ConfigurationProperties(prefix = "alipay")
public class AlipayProperties {
    private String appId;
    private String sellerId;
    private String gatewayUrl;
    private String merchantPrivateKey;
    private String alipayPublicKey;
    private String returnUrl;
    private String notifyUrl;
    private String format = "json";
    private String charset = "UTF-8";
    private String signType = "RSA2";
}
