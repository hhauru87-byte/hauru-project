package com.lzh.comon.upload;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.exception.BusinessException;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 课程作业标准允许上传的文件类型。
 *
 * <p>扩展名是最终安全边界，浏览器传来的 MIME 仅用于生成与 PUT 请求一致的签名。</p>
 */
public final class HomeworkFileTypes {

    public static final String ACCEPT_DESCRIPTION = "md、txt、pdf、doc/docx、xls/xlsx、ppt/pptx、zip、png、jpg/jpeg";

    private static final Map<String, String> CANONICAL_CONTENT_TYPES = Map.ofEntries(
            Map.entry("md", "text/markdown"),
            Map.entry("txt", "text/plain"),
            Map.entry("pdf", "application/pdf"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("zip", "application/zip"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("mp3", "audio/mpeg"),
            Map.entry("wav", "audio/wav"),
            Map.entry("ogg", "audio/ogg"),
            Map.entry("m4a", "audio/mp4"),
            Map.entry("aac", "audio/aac"),
            Map.entry("mp4", "video/mp4")
    );

    private static final Set<String> GENERIC_CONTENT_TYPES = Set.of("application/octet-stream", "binary/octet-stream");

    private HomeworkFileTypes() {
    }

    /** 校验文件名并返回小写扩展名。 */
    public static String requireExtension(String fileName) {
        if (!StringUtils.hasText(fileName)) throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID);
        String value = fileName.trim();
        int dot = value.lastIndexOf('.');
        String extension = dot >= 0 && dot < value.length() - 1
                ? value.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!CANONICAL_CONTENT_TYPES.containsKey(extension)) {
            throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID);
        }
        return extension;
    }

    /**
     * 规范化参与预签名的 Content-Type；空值和通用二进制类型使用扩展名对应的标准 MIME。
     */
    public static String normalizeContentType(String fileName, String rawContentType) {
        String extension = requireExtension(fileName);
        String canonical = CANONICAL_CONTENT_TYPES.get(extension);
        if (!StringUtils.hasText(rawContentType)) return canonical;
        String contentType = rawContentType.trim().toLowerCase(Locale.ROOT);
        if (GENERIC_CONTENT_TYPES.contains(contentType)) return canonical;
        if (!canonical.equals(contentType)) throw BusinessException.of(CommonCode.TOS_FILE_TYPE_INVALID);
        return contentType;
    }
}
