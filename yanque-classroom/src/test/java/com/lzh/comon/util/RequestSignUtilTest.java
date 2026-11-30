package com.lzh.comon.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestSignUtilTest {

    @Test
    void shouldGenerateStableCanonicalQueryAndHmacSignature() {
        Map<String, String[]> query = new LinkedHashMap<>();
        query.put("status", new String[]{"ACTIVE"});
        query.put("nickname", new String[]{"燕雀"});

        String canonicalQuery = RequestSignUtil.canonicalizeQuery(query);
        assertEquals(
                "nickname=%E7%87%95%E9%9B%80&status=ACTIVE",
                canonicalQuery);

        String body = "{\"nickname\":\"燕雀\",\"status\":\"ACTIVE\"}";
        String bodyHash = RequestSignUtil.sha256Hex(body.getBytes(StandardCharsets.UTF_8));
        assertEquals(
                "c2ab7ccd5a201150ef884c213f19c4a37f6182f48447097a62a0fa70fd941678",
                bodyHash);

        String canonicalText = RequestSignUtil.buildCanonicalText(
                "put",
                "/api/sysUser/9",
                canonicalQuery,
                bodyHash,
                "1787644800000",
                "00112233445566778899aabbccddeeff");

        String sign = RequestSignUtil.hmacSha256Hex(
                "dGVzdC1zaWduLXNlY3JldA",
                canonicalText);
        assertEquals(
                "10a61d41bf97a11bac265e4a7749b58da0cb29537375ad693a9059f2038b9925",
                sign);
    }

    @Test
    void shouldCompareSignaturesInConstantTime() {
        String sign = "10a61d41bf97a11bac265e4a7749b58da0cb29537375ad693a9059f2038b9925";
        assertTrue(RequestSignUtil.constantTimeEquals(sign, sign));
        assertFalse(RequestSignUtil.constantTimeEquals(sign, sign.substring(1)));
    }
}
