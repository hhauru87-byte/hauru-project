package com.lzh.comon.upload.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

/** 上传预签名响应；前端按 headers 原样 PUT 文件。 */
@Data
@AllArgsConstructor
public class UploadPresignRes {
    private String uploadUrl;
    private String objectKey;
    /** 有效期，单位秒。 */
    private Long expires;
    /** 参与签名且允许浏览器设置的请求头。 */
    private Map<String, String> headers;
}
