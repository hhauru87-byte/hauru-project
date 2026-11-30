package com.lzh.mcp.models.mcp.pojo.vo;

import lombok.Data;

/**
 * 本地教学版文件上传和下载地址响应。
 *
 * @author lzh
 */
@Data
public class StudioFilePresignRes {

    private String skillCode;
    private String resourceUri;
    private String objectKey;
    private String uploadUrl;
    private String downloadUrl;
}
