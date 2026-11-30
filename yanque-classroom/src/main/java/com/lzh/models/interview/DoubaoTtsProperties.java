package com.lzh.models.interview;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 豆包语音合成 2.0 配置；API Key 可复用录音识别的本地密钥。 */
@Data
@Component
@ConfigurationProperties(prefix = "interview.tts")
public class DoubaoTtsProperties {
    private boolean enabled;
    private String endpoint = "https://openspeech.bytedance.com/api/v3/tts/unidirectional";
    private String apiKey;
    private String resourceId = "seed-tts-2.0";
    private String speaker;
    private int requestTimeoutSeconds = 60;
}
