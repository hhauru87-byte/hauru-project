package com.lzh.models.interview;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 豆包录音文件识别 2.0 标准版配置；密钥仅从本地密钥文件或环境变量注入。 */
@Data
@Component
@ConfigurationProperties(prefix = "interview.recording-asr")
public class RecordingAsrProperties {
    private boolean enabled;
    private String submitUrl;
    private String queryUrl;
    private String apiKey;
    private String resourceId = "volc.seedasr.auc";
    private long pollDelayMillis = 5000L;
    private long timeoutMinutes = 120L;
}
