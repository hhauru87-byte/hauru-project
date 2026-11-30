package com.lzh.mcp.models.mcp.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lzh.mcp.common.exception.BusinessException;
import com.lzh.mcp.models.mcp.mapper.McpRequestConfigMapper;
import com.lzh.mcp.models.mcp.pojo.entity.McpRequestConfigEntity;
import com.lzh.mcp.models.mcp.service.RequestConfigExecuteService;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * API 请求配置执行服务实现类。
 *
 * @author lzh
 */
@Service
public class RequestConfigExecuteServiceImpl implements RequestConfigExecuteService {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{([^}]+)}}");
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");
    private static final ConcurrentHashMap<String, AtomicInteger> RATE_COUNTER_MAP = new ConcurrentHashMap<String, AtomicInteger>();

    @Autowired
    private McpRequestConfigMapper requestConfigMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private final OkHttpClient httpClient = new OkHttpClient();

    /**
     * 根据配置 Key 执行已保存的 API 配置。
     *
     * @param configKey API 配置 Key
     * @param params    本次运行参数
     * @return API 调用结果
     */
    @Override
    public Object execute(String configKey, Map<String, Object> params) {
        // 1、根据 configKey 查询已保存 API 配置。
        if (configKey == null || configKey.trim().isEmpty()) {
            BusinessException.of(400, "API 配置 Key 不能为空");
        }
        McpRequestConfigEntity entity = requestConfigMapper.selectByConfigKey(configKey.trim());
        if (entity == null) {
            BusinessException.of(404, "API 配置不存在: " + configKey);
        }

        // 2、运行时调用只允许执行已启用配置。
        if (!Integer.valueOf(1).equals(entity.getIsEnabled())) {
            BusinessException.of(400, "API 配置已禁用: " + configKey);
        }

        // 3、复用临时执行逻辑发起真实 HTTP 请求。
        return executeTemporary(entity, params);
    }

    /**
     * 执行一份未保存或已读取的临时 API 配置。
     *
     * @param entity API 配置实体
     * @param params 本次运行参数
     * @return API 调用结果
     */
    @Override
    public Object executeTemporary(McpRequestConfigEntity entity, Map<String, Object> params) {
        validateRequestConfig(entity);
        Map<String, Object> finalParams = mergeParams(parseObjectMap(entity.getParamsDefault()), params);
        checkRateLimit(entity);
        if (!"HTTP".equalsIgnoreCase(entity.getType())) {
            BusinessException.of(400, "当前版本只支持 HTTP 类型 API");
        }
        return executeHttp(entity, finalParams);
    }

    /**
     * 校验 API 配置是否具备执行条件。
     *
     * @param entity API 配置实体
     */
    private void validateRequestConfig(McpRequestConfigEntity entity) {
        if (entity == null) {
            BusinessException.of(400, "API 配置不能为空");
        }
        if (entity.getUrl() == null || entity.getUrl().trim().isEmpty()) {
            BusinessException.of(400, "API 请求地址不能为空");
        }
        if (entity.getMethod() == null || entity.getMethod().trim().isEmpty()) {
            entity.setMethod("GET");
        }
        if (entity.getType() == null || entity.getType().trim().isEmpty()) {
            entity.setType("HTTP");
        }
        if (entity.getHeaders() == null || entity.getHeaders().trim().isEmpty()) {
            entity.setHeaders("{}");
        }
        if (entity.getParamsDefault() == null || entity.getParamsDefault().trim().isEmpty()) {
            entity.setParamsDefault("{}");
        }
    }

    /**
     * 执行 HTTP 请求。
     * entity 是啥 ??
     * URL 参数  方式 --> 手动的去发送一个HTTP请求
     *
     * @param entity API 配置实体
     * @param params 最终请求参数
     * @return HTTP 执行结果
     */
    private Object executeHttp(McpRequestConfigEntity entity, Map<String, Object> params) {
        try {
            String method = entity.getMethod().trim().toUpperCase();
            String url = replacePlaceholder(entity.getUrl(), params);
            String bodyText = replacePlaceholder(entity.getBodyTemplate(), params);
            Map<String, String> headerMap = parseStringMap(entity.getHeaders());
            // Hutool 工具包
            OkHttpClient client = httpClient.newBuilder()
                    .connectTimeout(defaultInteger(entity.getConnectTimeoutMs(), 5000), TimeUnit.MILLISECONDS)
                    .readTimeout(defaultInteger(entity.getReadTimeoutMs(), 15000), TimeUnit.MILLISECONDS)
                    .build();

            Request.Builder requestBuilder = new Request.Builder().url(url);
            for (Map.Entry<String, String> entry : headerMap.entrySet()) {
                requestBuilder.header(entry.getKey(), entry.getValue());
            }

            RequestBody requestBody = null;
            if (needRequestBody(method)) {
                requestBody = RequestBody.create(bodyText == null ? "{}" : bodyText, JSON_MEDIA_TYPE);
                if (!hasContentType(headerMap)) {
                    requestBuilder.header("Content-Type", "application/json; charset=UTF-8");
                }
            }

            Request request = requestBuilder.method(method, requestBody).build();
            // 发送请求到目标的URL地址
            try (Response response = client.newCall(request).execute()) {
                ResponseBody responseBody = response.body();
                Map<String, Object> result = new LinkedHashMap<String, Object>();
                result.put("status", response.code());
                result.put("body", responseBody == null ? "" : responseBody.string().trim());
                // 解析到响应体 然后返回
                return result;
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            BusinessException.of(500, "HTTP 请求失败: " + exception.getMessage());
            return null;
        }
    }

    /**
     * 合并默认参数和运行时参数。
     *
     * @param defaultParams 默认参数
     * @param runtimeParams 运行时参数
     * @return 合并后的参数
     */
    private Map<String, Object> mergeParams(Map<String, Object> defaultParams, Map<String, Object> runtimeParams) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        if (defaultParams != null) {
            result.putAll(defaultParams);
        }
        if (runtimeParams != null) {
            result.putAll(runtimeParams);
        }
        return result;
    }

    /**
     * 替换模板中的 {{参数名}} 占位符。
     *
     * @param template 模板文本
     * @param params   参数 Map
     * @return 替换后的文本
     */
    private String replacePlaceholder(String template, Map<String, Object> params) {
        if (template == null) {
            return null;
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1).trim();
            Object value = params == null ? null : params.get(key);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(value == null ? "" : String.valueOf(value)));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    /**
     * 解析 JSON 对象为 Map。
     *
     * @param json JSON 字符串
     * @return Map 对象
     */
    private Map<String, Object> parseObjectMap(String json) {
        try {
            if (json == null || json.trim().isEmpty()) {
                return new LinkedHashMap<String, Object>();
            }
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception exception) {
            BusinessException.of(400, "JSON 对象格式不正确");
            return new LinkedHashMap<String, Object>();
        }
    }

    /**
     * 解析请求头 JSON。
     *
     * @param json 请求头 JSON
     * @return 请求头 Map
     */
    private Map<String, String> parseStringMap(String json) {
        Map<String, Object> objectMap = parseObjectMap(json);
        Map<String, String> result = new LinkedHashMap<String, String>();
        for (Map.Entry<String, Object> entry : objectMap.entrySet()) {
            if (entry.getValue() != null) {
                result.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
        return result;
    }

    /**
     * 执行课堂版单机限流检查。
     *
     * @param entity API 配置实体
     */
    private void checkRateLimit(McpRequestConfigEntity entity) {
        Integer limit = entity.getRateLimitPerMinute();
        if (limit == null || limit <= 0) {
            return;
        }
        String key = entity.getConfigKey() + ":" + (System.currentTimeMillis() / 60000);
        // 这个限流使用的是本地的 原子类进行限流 并不是使用的Redis的分布式锁
        AtomicInteger counter = RATE_COUNTER_MAP.get(key);
        if (counter == null) {
            counter = new AtomicInteger(0);
            RATE_COUNTER_MAP.put(key, counter);
        }
        if (counter.incrementAndGet() > limit) {
            BusinessException.of(429, "API 调用超过每分钟限流: " + entity.getConfigKey());
        }
    }

    /**
     * 判断 HTTP 方法是否需要请求体。
     *
     * @param method HTTP 方法
     * @return 是否需要请求体
     */
    private boolean needRequestBody(String method) {
        return !"GET".equals(method) && !"HEAD".equals(method);
    }

    /**
     * 判断请求头中是否已经存在 Content-Type。
     *
     * @param headerMap 请求头 Map
     * @return 是否存在 Content-Type
     */
    private boolean hasContentType(Map<String, String> headerMap) {
        if (headerMap == null) {
            return false;
        }
        for (String key : headerMap.keySet()) {
            if ("Content-Type".equalsIgnoreCase(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取整数默认值。
     *
     * @param value        原始值
     * @param defaultValue 默认值
     * @return 最终值
     */
    private Integer defaultInteger(Integer value, Integer defaultValue) {
        return value == null ? defaultValue : value;
    }
}
