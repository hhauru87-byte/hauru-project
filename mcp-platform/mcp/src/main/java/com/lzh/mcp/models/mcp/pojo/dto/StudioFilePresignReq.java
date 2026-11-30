package com.lzh.mcp.models.mcp.pojo.dto;

import lombok.Data;

/**
 * 创作空间文件上传地址请求。
 *
 * @author lzh
 */
@Data
public class StudioFilePresignReq {

    private String skillCode;
    private String resourceUri;
    private String fileName;
    private Long fileSize;
}
