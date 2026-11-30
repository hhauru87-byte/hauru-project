package com.lzh.models.order;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 创建支付宝客户端；配置校验在真正发起支付时执行，且绝不输出密钥。 */
@Configuration
public class AlipayConfiguration {
    @Bean
    public AlipayClient alipayClient(AlipayProperties properties) {
        // 允许其它模块在未配置沙箱密钥时正常启动；支付接口会返回明确的配置提示。
        return new DefaultAlipayClient(properties.getGatewayUrl(), properties.getAppId(),
                properties.getMerchantPrivateKey(), properties.getFormat(), properties.getCharset(),
                properties.getAlipayPublicKey(), properties.getSignType());
    }
}