package com.lzh.comon.filter;

import com.lzh.comon.constants.LogConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 请求链路追踪过滤器单元测试。
 */
class RequestTraceFilterTest {

    /** 直接测试过滤器核心行为，不需要启动完整 Spring 容器。 */
    private final RequestTraceFilter filter = new RequestTraceFilter();

    /** 每个测试结束后清空当前线程 MDC，避免测试之间互相影响。 */
    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    /** 验证合法的客户端 guid 会被沿用，并原样写入响应头。 */
    @Test
    void shouldReuseValidRequestGuidAndReturnItInResponse() throws Exception {
        String requestGuid = "request-guid-123456";
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(LogConstants.REQUEST_GUID_HEADER, requestGuid);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> guidInsideChain = new AtomicReference<>();

        // 在过滤器链内部读取 MDC，模拟 Controller 执行期间读取当前请求 guid。
        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                guidInsideChain.set(MDC.get(LogConstants.MDC_GUID_KEY)));

        assertEquals(requestGuid, guidInsideChain.get());
        assertEquals(requestGuid, response.getHeader(LogConstants.REQUEST_GUID_HEADER));

        // 过滤器执行结束后必须清理 MDC，避免线程复用时发生请求串号。
        assertNull(MDC.get(LogConstants.MDC_GUID_KEY));
    }

    /** 验证缺失或非法的 guid 会被替换为后端生成的 32 位 guid。 */
    @Test
    void shouldGenerateGuidWhenHeaderIsMissingOrInvalid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(LogConstants.REQUEST_GUID_HEADER, "bad guid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> guidInsideChain = new AtomicReference<>();

        filter.doFilter(request, response, (servletRequest, servletResponse) ->
                guidInsideChain.set(MDC.get(LogConstants.MDC_GUID_KEY)));

        String generatedGuid = response.getHeader(LogConstants.REQUEST_GUID_HEADER);
        assertNotNull(generatedGuid);
        assertEquals(32, generatedGuid.length());
        assertEquals(generatedGuid, guidInsideChain.get());
        assertNull(MDC.get(LogConstants.MDC_GUID_KEY));
    }
}
