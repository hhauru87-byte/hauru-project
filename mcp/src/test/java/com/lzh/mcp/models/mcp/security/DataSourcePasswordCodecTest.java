package com.lzh.mcp.models.mcp.security;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 数据源密码加密兼容性测试。
 *
 * @author lzh
 */
class DataSourcePasswordCodecTest {

    /**
     * 校验新保存的密码使用 AES 密文并且可以正确解密。
     */
    @Test
    void shouldEncryptAndDecryptPassword() {
        DataSourcePasswordCodec codec = new DataSourcePasswordCodec("classroom-test-secret");
        String encrypted = codec.encrypt("root123456");

        Assertions.assertNotEquals("root123456", encrypted);
        Assertions.assertTrue(encrypted.startsWith("AES:"));
        Assertions.assertEquals("root123456", codec.decrypt(encrypted));
    }

    /**
     * 校验项目早期保存的 Base64 密码仍然可以使用。
     */
    @Test
    void shouldReadLegacyBase64Password() {
        DataSourcePasswordCodec codec = new DataSourcePasswordCodec("classroom-test-secret");
        String legacyPassword = Base64.getEncoder()
                .encodeToString("legacy-password".getBytes(StandardCharsets.UTF_8));

        Assertions.assertEquals("legacy-password", codec.decrypt(legacyPassword));
    }
}
