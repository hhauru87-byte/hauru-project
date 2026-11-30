package com.lzh.comon.upload.pojo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 申请 TOS 上传预签名地址的请求。 */
@Data
public class UploadPresignReq {
    /** 前端生成的业务对象 Key，不包含桶名。 */
    @NotBlank(message = "对象Key不能为空")
    @Size(max = 500, message = "对象Key不能超过500个字符")
    private String objectKey;
    /** 浏览器识别的文件 MIME 类型；后端会结合扩展名校验并规范化。 */
    @Size(max = 100, message = "文件类型不能超过100个字符")
    private String contentType;
}
