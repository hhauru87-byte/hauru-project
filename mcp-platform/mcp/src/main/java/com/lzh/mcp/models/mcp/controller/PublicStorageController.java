package com.lzh.mcp.models.mcp.controller;

import com.lzh.mcp.models.mcp.service.LocalFileStorageService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;

/**
 * 本地教学版公开文件上传和下载接口。
 *
 * @author lzh
 */
@RestController
@RequestMapping("/api/public/storage")
public class PublicStorageController {

    @Autowired
    private LocalFileStorageService localFileStorageService;

    /**
     * 上传文件内容。
     *
     * @param objectKey 文件对象 Key
     * @param inputStream 请求体文件流
     * @return 固定成功标记
     * @throws Exception 上传异常
     */
    @PutMapping("/upload")
    public String upload(@RequestParam String objectKey, InputStream inputStream) throws Exception {
        localFileStorageService.save(objectKey, inputStream);
        return "OK";
    }

    /**
     * 下载文件内容。
     *
     * @param objectKey 文件对象 Key
     * @param response HTTP 响应
     * @throws Exception 下载异常
     */
    @GetMapping("/download")
    public void download(@RequestParam String objectKey, HttpServletResponse response) throws Exception {
        byte[] bytes = localFileStorageService.readBytes(objectKey);
        response.setContentType("text/markdown;charset=UTF-8");
        response.getOutputStream().write(bytes);
    }
}
