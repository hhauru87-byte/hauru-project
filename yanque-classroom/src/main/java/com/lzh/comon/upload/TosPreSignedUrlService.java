package com.lzh.comon.upload;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.config.SystemConfig;
import com.lzh.comon.config.SystemConfigService;
import com.lzh.comon.config.TosProperties;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.upload.pojo.DownloadPresignRes;
import com.lzh.comon.upload.pojo.TosDownloadedObject;
import com.lzh.comon.upload.pojo.UploadPresignRes;
import com.volcengine.tos.TOSV2;
import com.volcengine.tos.TOSV2ClientBuilder;
import com.volcengine.tos.TosException;
import com.volcengine.tos.comm.HttpMethod;
import com.volcengine.tos.comm.TosHeader;
import com.volcengine.tos.model.object.PreSignedURLInput;
import com.volcengine.tos.model.object.PreSignedURLOutput;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * TOS 预签名服务。
 *
 * <p>仅授权课程作业标准、正式作业和答案目录，防止调用者借预签名接口读写桶内其它对象。</p>
 */
@Service
public class TosPreSignedUrlService {

    public static final String HOMEWORK_TEMPLATE_PREFIX = "course/homework-template/";
    /** 管理端发布的作业正文目录，下一层必须是班级 ID。 */
    public static final String HOMEWORK_CONTENT_PREFIX = "homework/content/";
    /** 管理端发布的作业答案目录，下一层必须是作业 ID。 */
    public static final String HOMEWORK_ANSWER_PREFIX = "homework/answer/";
    /** 学生提交目录；具体学生和作业归属由学生端业务服务进一步校验。 */
    public static final String HOMEWORK_SUBMISSION_PREFIX = "homework/submission/";
    /** AI知识库原始Markdown目录，下一层必须是知识库ID。 */
    public static final String KNOWLEDGE_BASE_PREFIX = "knowledge-bases/";
    /** 学生当前简历目录；业务层还会校验下一层必须是当前学生 ID。 */
    public static final String STUDENT_RESUME_PREFIX = "student/resume/";
    /** 学生真实面试录音目录；业务层继续校验下一层必须是当前学生 ID。 */
    public static final String STUDENT_INTERVIEW_RECORDING_PREFIX = "student/interview-recording/";
    /** 学生模拟面试每轮回答录音目录。 */
    public static final String STUDENT_INTERVIEW_ANSWER_PREFIX = "student/interview-answer/";
    private static final long MIN_EXPIRE_SECONDS = 60L;
    private static final long MAX_EXPIRE_SECONDS = 7 * 24 * 60 * 60L;
    private static final int MAX_PREVIEW_BYTES = 20 * 1024 * 1024;
    private static final Set<String> FORBIDDEN_BROWSER_HEADERS = Set.of(
            "connection", "content-length", "cookie", "date", "host", "origin",
            "referer", "transfer-encoding", "user-agent", "via");

    private final TosProperties properties;
    private final SystemConfigService configService;
    private final HttpClient downloadClient;
    private volatile TOSV2 client;

    public TosPreSignedUrlService(TosProperties properties, SystemConfigService configService) {
        this.properties = properties;
        this.configService = configService;
        this.downloadClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /** 为课程作业标准文件创建 PUT 预签名地址。 */
    public UploadPresignRes createUploadUrl(String rawObjectKey, String rawContentType) {
        String objectKey = validateObjectKey(rawObjectKey);
        String contentType = HomeworkFileTypes.normalizeContentType(objectKey, rawContentType);
        long expires = normalizeExpires(configService.get(SystemConfig.TOS_UPLOAD_EXPIRE_SECONDS));

        Map<String, String> headers = new HashMap<>();
        headers.put(TosHeader.HEADER_CONTENT_TYPE, contentType);
        PreSignedURLOutput output = createUrl(HttpMethod.PUT, objectKey, expires, headers, null);
        return new UploadPresignRes(output.getSignedUrl(), objectKey, expires,
                filterBrowserHeaders(output.getSignedHeader()));
    }

    /** 为已保存对象创建 GET 预签名地址，用于下载或 Markdown 预览。 */
    public DownloadPresignRes createDownloadUrl(String rawObjectKey) {
        String objectKey = validateObjectKey(rawObjectKey);
        long expires = normalizeExpires(configService.get(SystemConfig.TOS_PREVIEW_EXPIRE_SECONDS));
        PreSignedURLOutput output = createUrl(HttpMethod.GET, objectKey, expires, null, null);
        return new DownloadPresignRes(output.getSignedUrl(), objectKey, expires);
    }

    /**
     * 由后端读取 TOS 文件，避免学生浏览器因对象存储 CORS 配置而无法预览。
     *
     * @param rawObjectKey 已通过业务权限校验的对象 Key
     * @return 文件字节和标准内容类型
     */
    public TosDownloadedObject downloadObject(String rawObjectKey) {
        String objectKey = validateObjectKey(rawObjectKey);
        DownloadPresignRes signed = createDownloadUrl(objectKey);
        HttpRequest request = HttpRequest.newBuilder(URI.create(signed.getDownloadUrl()))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = downloadClient.send(
                    request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                throw BusinessException.of(CommonCode.TOS_PRESIGN_FAILED, "读取作业文件失败");
            }
            try (InputStream input = response.body()) {
                byte[] content = input.readNBytes(MAX_PREVIEW_BYTES + 1);
                if (content.length > MAX_PREVIEW_BYTES) {
                    throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID, "预览文件不能超过20MB");
                }
                return new TosDownloadedObject(
                        content, HomeworkFileTypes.normalizeContentType(objectKey, null));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw BusinessException.of(CommonCode.TOS_PRESIGN_FAILED, "读取作业文件被中断");
        } catch (IOException exception) {
            throw BusinessException.of(CommonCode.TOS_PRESIGN_FAILED, "读取作业文件失败");
        }
    }

    /** 统一创建预签名，签名过程在本地完成，不会把文件内容发送给后端或 SDK。 */
    private PreSignedURLOutput createUrl(String method, String objectKey, long expires,
                                         Map<String, String> headers, Map<String, String> query) {
        validateTosConfiguration();
        try {
            PreSignedURLInput input = new PreSignedURLInput()
                    .setHttpMethod(method)
                    .setBucket(properties.getBucketName().trim())
                    .setKey(objectKey)
                    .setExpires(expires)
                    .setHeader(headers)
                    .setQuery(query);
            return getClient().preSignedURL(input);
        } catch (TosException exception) {
            throw BusinessException.of(CommonCode.TOS_PRESIGN_FAILED,
                    "生成TOS预签名失败：" + exception.getMessage());
        }
    }

    /** 校验业务目录、路径穿越和允许的业务文件扩展名。 */
    private String validateObjectKey(String rawObjectKey) {
        if (!StringUtils.hasText(rawObjectKey)) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID, "对象Key不能为空");
        }
        String objectKey = rawObjectKey.trim();
        boolean allowedBusinessPrefix = objectKey.startsWith(HOMEWORK_TEMPLATE_PREFIX)
                || objectKey.startsWith(HOMEWORK_CONTENT_PREFIX)
                || objectKey.startsWith(HOMEWORK_ANSWER_PREFIX)
                || objectKey.startsWith(HOMEWORK_SUBMISSION_PREFIX)
                || objectKey.startsWith(KNOWLEDGE_BASE_PREFIX)
                || objectKey.startsWith(STUDENT_RESUME_PREFIX)
                || objectKey.startsWith(STUDENT_INTERVIEW_RECORDING_PREFIX)
                || objectKey.startsWith(STUDENT_INTERVIEW_ANSWER_PREFIX);
        if (objectKey.startsWith("/") || objectKey.contains("..")
                || objectKey.contains("\\") || !allowedBusinessPrefix) {
            throw BusinessException.of(CommonCode.TOS_OBJECT_KEY_INVALID,
                    "文件必须位于课程作业、学生提交、简历或AI知识库专属目录");
        }
        HomeworkFileTypes.requireExtension(objectKey);
        return objectKey;
    }

    /** TOS 预签名有效期限定为 1 分钟至 7 天，防止动态配置误填。 */
    private long normalizeExpires(Long expires) {
        if (expires == null) return MIN_EXPIRE_SECONDS;
        return Math.max(MIN_EXPIRE_SECONDS, Math.min(MAX_EXPIRE_SECONDS, expires));
    }

    /** 过滤浏览器禁止主动设置的请求头，避免 fetch 在上传前直接报错。 */
    private Map<String, String> filterBrowserHeaders(Map<String, String> signedHeaders) {
        Map<String, String> result = new HashMap<>();
        if (signedHeaders == null) return result;
        signedHeaders.forEach((key, value) -> {
            if (!FORBIDDEN_BROWSER_HEADERS.contains(key.toLowerCase(Locale.ROOT))) {
                result.put(key, value);
            }
        });
        return result;
    }

    /** 延迟初始化客户端，应用启动不会因为暂时未使用上传功能而访问 TOS。 */
    private TOSV2 getClient() {
        TOSV2 current = client;
        if (current != null) return current;
        synchronized (this) {
            if (client == null) {
                // SDK 四参数重载顺序是 region、endpoint、accessKey、secretKey，不能交换前两项。
                client = new TOSV2ClientBuilder().build(
                        properties.getRegion().trim(), properties.getEndpoint().trim(),
                        properties.getAccessKey().trim(), properties.getSecretKey().trim());
            }
            return client;
        }
    }

    /** 在签发权限前验证所有敏感配置都已提供。 */
    private void validateTosConfiguration() {
        if (!StringUtils.hasText(properties.getEndpoint())
                || !StringUtils.hasText(properties.getRegion())
                || !StringUtils.hasText(properties.getBucketName())
                || !StringUtils.hasText(properties.getAccessKey())
                || !StringUtils.hasText(properties.getSecretKey())) {
            throw BusinessException.of(CommonCode.TOS_CONFIG_MISSING);
        }
    }

    /** 应用关闭时释放 SDK 连接池。 */
    @PreDestroy
    public void close() throws IOException {
        if (client != null) client.close();
    }
}
