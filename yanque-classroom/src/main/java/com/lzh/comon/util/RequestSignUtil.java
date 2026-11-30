package com.lzh.comon.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * 请求签名工具：统一签名原文、查询参数编码和摘要算法。
 */
public final class RequestSignUtil {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final HexFormat HEX_FORMAT = HexFormat.of();

    private RequestSignUtil() {
    }

    /**
     * 固定顺序生成签名原文，各字段使用换行符分隔。
     */
    public static String buildCanonicalText(String method, String path, String canonicalQuery,
                                            String bodyHash, String timestamp, String nonce) {
        return String.join("\n",
                method.toUpperCase(),
                path,
                canonicalQuery,
                bodyHash,
                timestamp,
                nonce);
    }

    /**
     * 对请求参数进行 RFC 3986 编码，按“编码后的键=编码后的值”排序。
     */
    public static String canonicalizeQuery(Map<String, String[]> parameterMap) {
        List<String> pairs = new ArrayList<>();
        parameterMap.forEach((key, values) -> {
            String encodedKey = rfc3986Encode(key);
            if (values == null || values.length == 0) {
                pairs.add(encodedKey + "=");
                return;
            }
            Arrays.stream(values)
                    .map(value -> encodedKey + "=" + rfc3986Encode(value == null ? "" : value))
                    .forEach(pairs::add);
        });
        pairs.sort(String::compareTo);
        return String.join("&", pairs);
    }

    /** 使用 SHA-256 计算请求体摘要并返回小写十六进制。 */
    public static String sha256Hex(byte[] body) {
        try {
            return HEX_FORMAT.formatHex(MessageDigest.getInstance("SHA-256").digest(body));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前运行环境不支持 SHA-256", exception);
        }
    }

    /** 使用登录时生成的 signSecret 计算 HMAC-SHA256。 */
    public static String hmacSha256Hex(String secret, String canonicalText) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return HEX_FORMAT.formatHex(mac.doFinal(canonicalText.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("计算请求签名失败", exception);
        }
    }

    /** 使用常量时间比较，避免普通字符串比较泄露签名差异位置。 */
    public static boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    /** 严格按照 RFC 3986 对 UTF-8 字节进行百分号编码。 */
    private static String rfc3986Encode(String value) {
        StringBuilder result = new StringBuilder();
        for (byte current : value.getBytes(StandardCharsets.UTF_8)) {
            int unsigned = current & 0xff;
            if ((unsigned >= 'a' && unsigned <= 'z')
                    || (unsigned >= 'A' && unsigned <= 'Z')
                    || (unsigned >= '0' && unsigned <= '9')
                    || unsigned == '-' || unsigned == '.' || unsigned == '_'
                    || unsigned == '~') {
                result.append((char) unsigned);
            } else {
                result.append('%');
                result.append(Character.toUpperCase(Character.forDigit(unsigned >> 4, 16)));
                result.append(Character.toUpperCase(Character.forDigit(unsigned & 0xf, 16)));
            }
        }
        return result.toString();
    }
}
