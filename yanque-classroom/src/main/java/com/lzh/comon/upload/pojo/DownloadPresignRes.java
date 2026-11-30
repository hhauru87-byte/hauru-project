package com.lzh.comon.upload.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 下载或预览预签名响应。 */
@Data
@AllArgsConstructor
public class DownloadPresignRes {
    private String downloadUrl;
    private String objectKey;
    /** 有效期，单位秒。 */
    private Long expires;
}
