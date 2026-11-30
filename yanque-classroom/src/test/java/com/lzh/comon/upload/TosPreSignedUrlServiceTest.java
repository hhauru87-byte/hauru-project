package com.lzh.comon.upload;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.config.SystemConfig;
import com.lzh.comon.config.SystemConfigService;
import com.lzh.comon.config.TosProperties;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.pojo.UploadPresignRes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** TOS 预签名安全边界与 SDK 调用测试，不会实际上传文件。 */
class TosPreSignedUrlServiceTest {

    private TosPreSignedUrlService service;

    @BeforeEach
    void setUp() {
        TosProperties properties = new TosProperties();
        properties.setEndpoint("tos-cn-shanghai.volces.com");
        properties.setRegion("cn-shanghai");
        properties.setBucketName("yanque-test");
        properties.setAccessKey("test-access-key");
        properties.setSecretKey("test-secret-key");
        SystemConfigService config = mock(SystemConfigService.class);
        when(config.get(SystemConfig.TOS_UPLOAD_EXPIRE_SECONDS)).thenReturn(600L);
        when(config.get(SystemConfig.TOS_PREVIEW_EXPIRE_SECONDS)).thenReturn(300L);
        service = new TosPreSignedUrlService(properties, config);
    }

    @AfterEach
    void tearDown() throws Exception {
        service.close();
    }

    @Test
    void createsBrowserUsablePutSignature() {
        UploadPresignRes result = service.createUploadUrl(
                "course/homework-template/7/20260828/demo.md", "text/markdown");

        assertEquals(600L, result.getExpires());
        assertEquals("yanque-test.tos-cn-shanghai.volces.com", URI.create(result.getUploadUrl()).getHost());
        assertTrue(result.getUploadUrl().contains("demo.md"));
        assertTrue(result.getHeaders().entrySet().stream()
                .anyMatch(entry -> "content-type".equalsIgnoreCase(entry.getKey())
                        && "text/markdown".equals(entry.getValue())));
        assertFalse(result.getHeaders().keySet().stream().anyMatch("host"::equalsIgnoreCase));
    }

    @Test
    void rejectsPathTraversalAndOtherBusinessDirectories() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createUploadUrl("homework/../secret.md", "text/markdown"));
        assertEquals(CommonCode.TOS_OBJECT_KEY_INVALID.getCode(), exception.getCode());
    }

    @Test
    void acceptsCommonCourseStandardDocuments() {
        UploadPresignRes pdf = service.createUploadUrl(
                "course/homework-template/7/20260828/standard.pdf", "application/pdf");
        UploadPresignRes docx = service.createUploadUrl(
                "course/homework-template/7/20260828/standard.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

        assertTrue(pdf.getUploadUrl().contains("standard.pdf"));
        assertTrue(docx.getUploadUrl().contains("standard.docx"));
    }

    @Test
    void rejectsExecutableAndMismatchedMimeType() {
        assertThrows(BusinessException.class, () -> service.createUploadUrl(
                "course/homework-template/7/20260828/run.exe", "application/octet-stream"));
        assertThrows(BusinessException.class, () -> service.createUploadUrl(
                "course/homework-template/7/20260828/standard.pdf", "image/png"));
    }}
