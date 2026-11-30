package com.lzh.comon.interceptor;

import com.lzh.comon.apires.CommonCode;
import com.lzh.comon.constants.JwtConstants;
import com.lzh.comon.exception.BusinessException;
import com.lzh.comon.filter.CachedBodyHttpServletRequest;
import com.lzh.comon.util.RedisUtil;
import com.lzh.comon.util.RequestSignUtil;
import com.lzh.comon.util.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RequestSignInterceptorTest {

    private static final long USER_ID = 7L;
    private static final String SECRET = "mock-sign-secret";
    private static final String NONCE = "00112233445566778899aabbccddeeff";
    private static final String BODY = "{\"nickname\":\"燕雀\"}";

    @AfterEach
    void clearUserContext() {
        UserContext.clear();
    }

    @Test
    void shouldVerifySignatureBeforeOccupyingNonce() throws Exception {
        RedisUtil redisUtil = mock(RedisUtil.class);
        String timestamp = System.currentTimeMillis() + "";
        CachedBodyHttpServletRequest request = createSignedRequest(timestamp, null);

        when(redisUtil.get(JwtConstants.SIGN_SECRET_KEY_PREFIX + USER_ID)).thenReturn(SECRET);
        when(redisUtil.setIfAbsent(
                eq(JwtConstants.SIGN_NONCE_KEY_PREFIX + USER_ID + ":" + NONCE),
                eq(timestamp),
                any(Duration.class))).thenReturn(true);
        UserContext.setUserId(USER_ID);

        boolean passed = new RequestSignInterceptor(redisUtil).preHandle(
                request, new MockHttpServletResponse(), new Object());

        assertTrue(passed);
        verify(redisUtil).setIfAbsent(
                eq(JwtConstants.SIGN_NONCE_KEY_PREFIX + USER_ID + ":" + NONCE),
                eq(timestamp),
                any(Duration.class));
    }

    @Test
    void shouldRejectInvalidSignatureWithoutWritingNonce() throws Exception {
        RedisUtil redisUtil = mock(RedisUtil.class);
        String timestamp = System.currentTimeMillis() + "";
        CachedBodyHttpServletRequest request = createSignedRequest(
                timestamp,
                "0".repeat(64));

        when(redisUtil.get(JwtConstants.SIGN_SECRET_KEY_PREFIX + USER_ID)).thenReturn(SECRET);
        UserContext.setUserId(USER_ID);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> new RequestSignInterceptor(redisUtil).preHandle(
                        request, new MockHttpServletResponse(), new Object()));

        assertEquals(CommonCode.SIGN_INVALID.getCode(), exception.getCode());
        verify(redisUtil, never()).setIfAbsent(any(), any(), any());
    }

    private CachedBodyHttpServletRequest createSignedRequest(
            String timestamp, String overriddenSign) throws Exception {
        MockHttpServletRequest rawRequest = new MockHttpServletRequest();
        rawRequest.setMethod("PUT");
        rawRequest.setContextPath("/yq-admin");
        rawRequest.setRequestURI("/yq-admin/api/sysUser/9");
        rawRequest.setContentType("application/json");
        rawRequest.setContent(BODY.getBytes(StandardCharsets.UTF_8));
        rawRequest.addParameter("status", "ACTIVE");

        String canonicalText = RequestSignUtil.buildCanonicalText(
                "PUT",
                "/api/sysUser/9",
                "status=ACTIVE",
                RequestSignUtil.sha256Hex(BODY.getBytes(StandardCharsets.UTF_8)),
                timestamp,
                NONCE);
        String sign = overriddenSign == null
                ? RequestSignUtil.hmacSha256Hex(SECRET, canonicalText)
                : overriddenSign;

        rawRequest.addHeader(JwtConstants.SIGN_TIMESTAMP_HEADER, timestamp);
        rawRequest.addHeader(JwtConstants.SIGN_NONCE_HEADER, NONCE);
        rawRequest.addHeader(JwtConstants.SIGN_HEADER, sign);
        return new CachedBodyHttpServletRequest(rawRequest);
    }
}
