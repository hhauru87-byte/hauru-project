package com.lzh.comon.upload.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 后端从 TOS 读取的文件内容，仅用于受权限保护的在线预览。 */
@Data
@AllArgsConstructor
public class TosDownloadedObject {
    private byte[] content;
    private String contentType;
}
