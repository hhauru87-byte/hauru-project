package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.models.mcp.service.LocalFileStorageService;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 本地教学版文件存储业务实现类。
 *
 * @author lzh
 */
@Service
public class LocalFileStorageServiceImpl implements LocalFileStorageService {

    private static final Path ROOT_PATH = Paths.get("target", "mcp-storage");

    /**
     * 保存上传文件。
     *
     * @param objectKey 文件对象 Key
     * @param inputStream 上传文件流
     * @throws IOException 文件保存异常
     */
    @Override
    public void save(String objectKey, InputStream inputStream) throws IOException {
        // 1、把对象 Key 转换成本地安全路径。
        Path filePath = safePath(objectKey);

        // 2、创建父目录。
        if (filePath.getParent() != null) {
            Files.createDirectories(filePath.getParent());
        }

        // 3、覆盖保存文件内容。
        Files.copy(inputStream, filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * 读取文件文本内容。
     *
     * @param objectKey 文件对象 Key
     * @return 文件文本
     */
    @Override
    public String readText(String objectKey) {
        byte[] bytes = readBytes(objectKey);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * 读取文件字节。
     *
     * @param objectKey 文件对象 Key
     * @return 文件字节
     */
    @Override
    public byte[] readBytes(String objectKey) {
        try {
            Path filePath = safePath(objectKey);
            if (!Files.exists(filePath)) {
                BusinessException.of(404, "文件不存在: " + objectKey);
            }
            return Files.readAllBytes(filePath);
        } catch (IOException exception) {
            BusinessException.of(500, "读取文件失败: " + exception.getMessage());
            return new byte[0];
        }
    }

    /**
     * 判断文件是否存在。
     *
     * @param objectKey 文件对象 Key
     * @return 是否存在
     */
    @Override
    public boolean exists(String objectKey) {
        return Files.exists(safePath(objectKey));
    }

    /**
     * 生成安全本地路径，避免对象 Key 跳出存储目录。
     *
     * @param objectKey 文件对象 Key
     * @return 本地文件路径
     */
    private Path safePath(String objectKey) {
        if (objectKey == null || objectKey.trim().isEmpty()) {
            BusinessException.of(400, "objectKey 不能为空");
        }
        Path root = ROOT_PATH.toAbsolutePath().normalize();
        Path filePath = root.resolve(objectKey).normalize();
        if (!filePath.startsWith(root)) {
            BusinessException.of(400, "objectKey 不合法");
        }
        return filePath;
    }
}
