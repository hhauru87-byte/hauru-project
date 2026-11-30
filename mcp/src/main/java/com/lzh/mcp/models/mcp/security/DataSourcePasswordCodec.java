package com.lzh.mcp.models.mcp.security;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.symmetric.AES;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

/**
 * 外部数据源密码加密和解密组件。
 *
 * @author lzh
 */
@Component
public class DataSourcePasswordCodec {

    private static final String AES_PREFIX = "AES:";

    private final AES passwordAes;

    /**
     * 使用后台密钥初始化数据源密码加密器。
     *
     * @param secret 后台 JWT 密钥
     */
    public DataSourcePasswordCodec(@Value("${bear.admin.jwt-secret}") String secret) {
        this.passwordAes = SecureUtil.aes(buildAesKey(secret));
    }

    /**
     * 加密数据源密码。
     *
     * @param password 数据库明文密码
     * @return 带格式前缀的 AES 密文
     */
    public String encrypt(String password) {
        if (password == null) {
            return null;
        }
        return AES_PREFIX + passwordAes.encryptBase64(password, StandardCharsets.UTF_8);
    }

    /**
     * 解密数据源密码。
     *
     * 兼容项目早期保存的 Base64 编码密码，用户下次修改数据源时会自动改用 AES 密文。
     *
     * @param encryptedPassword 数据库存储的密码密文
     * @return 数据库明文密码
     */
    public String decrypt(String encryptedPassword) {
        if (encryptedPassword == null || encryptedPassword.isEmpty()) {
            return "";
        }
        try {
            if (encryptedPassword.startsWith(AES_PREFIX)) {
                String cipherText = encryptedPassword.substring(AES_PREFIX.length());
                return passwordAes.decryptStr(cipherText, StandardCharsets.UTF_8);
            }
            byte[] decoded = Base64.getDecoder().decode(encryptedPassword);
            return new String(decoded, StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("数据源密码无法解密，请重新填写密码后保存", exception);
        }
    }

    /**
     * 根据后台密钥生成固定长度的 AES 密钥。
     *
     * @param secret 后台密钥
     * @return 16 字节 AES 密钥
     */
    private byte[] buildAesKey(String secret) {
        try {
            byte[] source = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(source);
            return Arrays.copyOf(digest, 16);
        } catch (Exception exception) {
            throw new IllegalStateException("初始化数据源密码加密器失败", exception);
        }
    }
}
