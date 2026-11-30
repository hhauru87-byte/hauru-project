package com.lzh.comon.aspect;

import com.alibaba.fastjson2.JSON;
import com.lzh.comon.exception.BusinessException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Controller 统一请求日志切面。
 *
 * <p>通过 AOP 环绕通知统一记录 Controller 的调用入口、方法名称、请求参数、执行耗时
 * 和异常信息，避免在每个接口方法中重复编写日志代码。</p>
 *
 * <p>请求 guid 不需要在本类中手动传递。{@code RequestTraceFilter} 已经将 guid 写入
 * MDC，Logback 输出本切面日志时会自动追加相同的 guid。</p>
 */
@Slf4j
@Aspect
@Component
public class ControllerLogAspect {

    /** 参数日志的最大长度，防止大对象或批量数据撑爆日志文件。 */
    private static final int MAX_PARAMETER_LENGTH = 2_000;

    /**
     * 对常见敏感字段进行脱敏，避免密码、Token 和签名密钥写入日志。
     */
    private static final Pattern SENSITIVE_FIELD_PATTERN = Pattern.compile(
            "(?i)(\"(?:password|token|signSecret|authorization|x-sign)\"\\s*:\\s*\")[^\"]*(\")");

    /**
     * 切入所有标记了 {@code @RestController} 的类。
     *
     * <p>后续新增 Controller 后无需单独配置，也会自动纳入统一日志。</p>
     */
    @Pointcut("@within(org.springframework.web.bind.annotation.RestController)")
    public void restControllerMethods() {
    }

    /**
     * 环绕 Controller 方法，分别记录调用开始、成功结果或异常以及执行耗时。
     *
     * @param joinPoint 当前被调用的 Controller 方法连接点
     * @return Controller 方法的原始返回结果
     * @throws Throwable 将原异常继续抛出，交给项目现有的全局异常处理器处理
     */
    @Around("restControllerMethods()")
    public Object logControllerInvocation(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取真实的 Controller 类名和方法名，例如 SysUserController.list。
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String controllerMethod = signature.getDeclaringType().getSimpleName()
                + "." + signature.getMethod().getName();

        // AOP 也可能在非 HTTP 场景被调用，因此取不到请求时使用“-”占位。
        HttpServletRequest request = getCurrentRequest();
        String httpMethod = request == null ? "-" : request.getMethod();
        String requestUri = request == null ? "-" : request.getRequestURI();

        // 过滤框架对象、脱敏敏感字段并限制参数长度后再写日志。
        String parameters = sanitizeArguments(joinPoint.getArgs());

        // 使用单调时钟统计耗时，不受系统时间被校准或修改的影响。
        long startNanos = System.nanoTime();
        log.info("Controller调用开始 httpMethod={} uri={} method={} params={}",
                httpMethod, requestUri, controllerMethod, parameters);

        try {
            // 执行真正的 Controller 方法。
            Object result = joinPoint.proceed();
            log.info("Controller调用成功 httpMethod={} uri={} method={} costMs={}",
                    httpMethod, requestUri, controllerMethod, elapsedMillis(startNanos));
            return result;
        } catch (Throwable throwable) {
            long costMs = elapsedMillis(startNanos);

            // 可预期的业务异常只记录警告和错误信息，避免产生大量无意义堆栈。
            if (throwable instanceof BusinessException) {
                log.warn("Controller调用失败 httpMethod={} uri={} method={} costMs={} error={}",
                        httpMethod, requestUri, controllerMethod, costMs, throwable.getMessage());
            } else {
                // 未预期的系统异常保留完整堆栈，便于定位具体代码位置。
                log.error("Controller调用异常 httpMethod={} uri={} method={} costMs={}",
                        httpMethod, requestUri, controllerMethod, costMs, throwable);
            }

            // 日志切面只负责记录，不能吞掉异常或改变原有业务行为。
            throw throwable;
        }
    }

    /**
     * 从 Spring 当前请求上下文中获取 HTTP 请求。
     *
     * @return 当前请求；不存在 HTTP 请求上下文时返回 {@code null}
     */
    private HttpServletRequest getCurrentRequest() {
        if (RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    /**
     * 将可以安全记录的 Controller 参数转换为 JSON，并完成敏感信息脱敏和长度限制。
     *
     * @param arguments Controller 方法的原始参数
     * @return 可安全写入日志的参数文本
     */
    private String sanitizeArguments(Object[] arguments) {
        List<Object> safeArguments = new ArrayList<>();
        for (Object argument : arguments) {
            // 请求、响应、上传文件等框架对象不适合序列化，也不应该进入业务日志。
            if (!isInfrastructureArgument(argument)) {
                safeArguments.add(argument);
            }
        }

        try {
            String json = JSON.toJSONString(safeArguments);

            // JSON 序列化后统一替换敏感字段值，避免登录密码和签名密钥泄露。
            String masked = SENSITIVE_FIELD_PATTERN.matcher(json)
                    .replaceAll("$1******$2");

            // 超长参数只保留前 2000 个字符，兼顾问题排查和日志体积。
            return masked.length() <= MAX_PARAMETER_LENGTH
                    ? masked
                    : masked.substring(0, MAX_PARAMETER_LENGTH) + "...(truncated)";
        } catch (Exception exception) {
            // 参数日志失败不能影响接口本身继续执行。
            return "[参数序列化失败]";
        }
    }

    /**
     * 判断参数是否属于不应写入日志的 Servlet、校验或文件上传对象。
     */
    private boolean isInfrastructureArgument(Object argument) {
        return argument instanceof ServletRequest
                || argument instanceof ServletResponse
                || argument instanceof BindingResult
                || argument instanceof MultipartFile
                || argument instanceof MultipartFile[];
    }

    /**
     * 将开始时间换算为已执行的毫秒数。
     */
    private long elapsedMillis(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }
}
