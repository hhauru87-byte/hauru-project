package com.lzh.mcp.models.mcp.service;

import java.io.IOException;
import java.io.InputStream;

/**
 * 本地教学版文件存储业务接口。
 *
 * @author lzh
 */
public interface LocalFileStorageService {

    /**
     * 保存上传文件。
     *
     * @param objectKey 文件对象 Key
     * @param inputStream 上传文件流
     * @throws IOException 文件保存异常
     */
    void save(String objectKey, InputStream inputStream) throws IOException;

    /**
     * 读取文件文本内容。
     *
     * @param objectKey 文件对象 Key
     * @return 文件文本
     */
    String readText(String objectKey);

    /**
     * 读取文件字节。
     *
     * @param objectKey 文件对象 Key
     * @return 文件字节
     */
    byte[] readBytes(String objectKey);

    /**
     * 判断文件是否存在。
     *
     * @param objectKey 文件对象 Key
     * @return 是否存在
     */
    boolean exists(String objectKey);
}
