package com.lzh.comon.upload;

import com.lzh.comon.annotation.RequirePermission;
import com.lzh.comon.apires.ApiResponse;
import com.lzh.comon.constants.PermissionCodes;
import com.lzh.comon.enums.Logical;
import com.lzh.comon.upload.pojo.DownloadPresignRes;
import com.lzh.comon.upload.pojo.UploadPresignReq;
import com.lzh.comon.upload.pojo.UploadPresignRes;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 文件上传和预览预签名 REST 接口。 */
@Validated
@RestController
@RequestMapping("/api/upload")
public class UploadPresignController {

    private final TosPreSignedUrlService presignService;

    public UploadPresignController(TosPreSignedUrlService presignService) {
        this.presignService = presignService;
    }

    /** 生成 PUT 上传地址；文件二进制随后由浏览器直接发送到 TOS。 */
    @PostMapping("/presign-upload")
    @RequirePermission(value = {PermissionCodes.HOMEWORK_TEMPLATE_WRITE, PermissionCodes.HOMEWORK_CREATE, PermissionCodes.HOMEWORK_ANSWER, PermissionCodes.KNOWLEDGE_DOCUMENT_INDEX}, logical = Logical.ANY)
    public ApiResponse<UploadPresignRes> createUploadUrl(@Valid @RequestBody UploadPresignReq req) {
        return ApiResponse.success(presignService.createUploadUrl(req.getObjectKey(), req.getContentType()));
    }

    /** 生成短时 GET 地址，用于预览或下载已保存的作业标准文件。 */
    @GetMapping("/presign-download")
    @RequirePermission(value = {PermissionCodes.HOMEWORK_TEMPLATE_LIST, PermissionCodes.HOMEWORK_LIST, PermissionCodes.KNOWLEDGE_DOCUMENT_READ}, logical = Logical.ANY)
    public ApiResponse<DownloadPresignRes> createDownloadUrl(
            @NotBlank(message = "对象Key不能为空") @RequestParam String objectKey) {
        return ApiResponse.success(presignService.createDownloadUrl(objectKey));
    }
}
