package com.lzh.mcp.models.mcp.service.impl;

import com.lzh.mcp.models.mcp.pojo.dto.GroovyScriptContext;
import com.lzh.mcp.models.mcp.pojo.vo.GroovyScriptResult;
import com.lzh.mcp.models.mcp.datasource.ExternalDataSourceSqlExecutor;
import com.lzh.mcp.models.mcp.service.GroovyScriptExecuteService;
import com.lzh.mcp.models.mcp.service.RequestConfigExecuteService;
import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Groovy 脚本执行服务实现类。
 *
 * @author lzh
 */
@Service
public class GroovyScriptExecuteServiceImpl implements GroovyScriptExecuteService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroovyScriptExecuteServiceImpl.class);

    private static final Long DEFAULT_TIMEOUT_MS = 30000L;

    @Autowired
    private RequestConfigExecuteService requestConfigExecuteService;

    @Autowired
    private ExternalDataSourceSqlExecutor sqlExecutor;

    private final ExecutorService executorService = Executors.newFixedThreadPool(4);

    /**
     * 执行动态工具脚本。
     *
     * @param script  Groovy 脚本文本
     * @param context 脚本上下文
     * @return 脚本执行结果
     */
    @Override
    public GroovyScriptResult execute(String script, GroovyScriptContext context) {
        long startTime = System.currentTimeMillis();
        try {
            // 1、先做简单安全检查，避免课堂项目执行明显危险脚本。
            validateScript(script);

            // 2、把后端允许脚本访问的数据放入 Binding。
            Binding binding = buildBinding(context);

            // 3、在线程池中执行脚本，避免脚本卡住当前 Web 请求线程。
            Future<Object> future = executorService.submit(new Callable<Object>() {
                /**
                 * 在线程池中执行 Groovy 脚本。
                 *
                 * @return 脚本返回值
                 */
                @Override
                public Object call() {
                    GroovyShell shell = new GroovyShell(binding);
                    return shell.evaluate(script);
                }
            });

            // 4、等待脚本返回，超过指定时间就认为失败。
            Long timeoutMs = context == null || context.getTimeoutMs() == null ? DEFAULT_TIMEOUT_MS : context.getTimeoutMs();
            Object result = future.get(timeoutMs, TimeUnit.MILLISECONDS);
            return GroovyScriptResult.success(result, System.currentTimeMillis() - startTime);
        } catch (TimeoutException exception) {
            return GroovyScriptResult.failure("脚本执行超时", System.currentTimeMillis() - startTime);
        } catch (Exception exception) {
            return GroovyScriptResult.failure(exception.getMessage(), System.currentTimeMillis() - startTime);
        }
    }

    /**
     * 构建 Groovy Binding。
     *
     * @param context 脚本上下文
     * @return Groovy Binding
     */
    private Binding buildBinding(GroovyScriptContext context) {
        // 创建一个 Binding 对象
        Binding binding = new Binding();
        // 创建一个空的Map 用于存储客户端传递过来的参数
        // 最后会把这个Map 放到 binding 对象中
        Map<String, Object> params = new LinkedHashMap<String, Object>();
        if (context != null && context.getParams() != null) {
            params.putAll(context.getParams());
        }
        // 把前面准备好的参数 都放到  binding 对象中
        binding.setVariable("params", params);
        binding.setVariable("userId", context == null ? null : context.getUserId());
        binding.setVariable("userName", context == null ? null : context.getUserName());
        binding.setVariable("toolName", context == null ? null : context.getToolName());
        // 给 runRequest 进行复制
        // 对应脚本中的 def result = runRequest.runRequest(
        binding.setVariable("runRequest", new ScriptRunRequest(requestConfigExecuteService,
                context == null ? null : context.getLinkedRequestKeyList()));
        binding.setVariable("runSql", new ScriptRunSql(sqlExecutor,
                context == null ? null : context.getLinkedDataSourceIdList()));
        return binding;
    }

    /**
     * 校验脚本是否包含明显危险内容。
     *
     * @param script Groovy 脚本文本
     */
    private void validateScript(String script) {
        if (script == null || script.trim().isEmpty()) {
            throw new IllegalArgumentException("Groovy 脚本不能为空");
        }
        String lowerScript = script.toLowerCase();
        if (lowerScript.contains("runtime.getruntime")
                || lowerScript.contains("system.exit")
                || lowerScript.contains("new file")
                || lowerScript.contains("processbuilder")
                || lowerScript.contains(".execute(")) {
            throw new IllegalArgumentException("Groovy 脚本包含危险调用");
        }
    }

    /**
     * 暴露给 Groovy 脚本的受控 API 调用入口。
     *
     * @author lzh
     */
    public static class ScriptRunRequest {

        private final RequestConfigExecuteService requestConfigExecuteService;
        private final List<String> allowedKeyList;

        /**
         * 创建受控 API 调用对象。
         *
         * @param requestConfigExecuteService API 请求配置执行服务
         * @param allowedKeyList             允许调用的 API Key 列表
         */
        public ScriptRunRequest(RequestConfigExecuteService requestConfigExecuteService, List<String> allowedKeyList) {
            this.requestConfigExecuteService = requestConfigExecuteService;
            // 客户端绑定好的API configKey
            this.allowedKeyList = allowedKeyList;
        }

        /**
         * 调用已登记的 API 请求配置。
         * runRequest 这个方法是有 Groovy 的框架进行调用的
         * unRequest.runRequest("aaa", [
         *     "keyword": params["keyword"] ?: "MCP"
         * ])
         * @param configKey API 配置 Key
         * @param params    请求参数
         * @return API 执行结果
         */
        public Object runRequest(String configKey, Map<String, Object> params) {
            LOGGER.warn("[MCP-DYNAMIC-TOOL] Groovy 调用 runRequest，configKey={}，parameterNames={}，API白名单={}",
                    configKey, params == null ? null : params.keySet(), allowedKeyList);
            if (!containsKey(configKey)) {
                LOGGER.error("[MCP-DYNAMIC-TOOL] runRequest 被白名单拒绝，configKey={}，API白名单={}",
                        configKey, allowedKeyList);
                throw new IllegalArgumentException("未关联的 API 配置: " + configKey);
            }
            return requestConfigExecuteService.execute(configKey, params);
        }

        /**
         * 判断当前 API Key 是否在白名单中。
         *
         * @param configKey API 配置 Key
         * @return 是否允许调用
         */
        private boolean containsKey(String configKey) {
            if (configKey == null || allowedKeyList == null) {
                return false;
            }
            // allowedKeyList 是Tool绑定好的白名单API 的configKey
            // configKey 是 Groovy 脚本中传递的参数 也就是 将要执行的 API 的configKey
            for (String item : allowedKeyList) {
                if (configKey.equals(item)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * 暴露给 Groovy 脚本的受控只读 SQL 调用入口。
     *
     * @author lzh
     */
    public static class ScriptRunSql {

        private static final Integer DEFAULT_LIMIT = 100;

        private final ExternalDataSourceSqlExecutor sqlExecutor;
        private final List<Long> allowedDataSourceIdList;

        /**
         * 创建受控只读 SQL 调用对象。
         *
         * @param sqlExecutor 只读 SQL 执行器
         * @param allowedDataSourceIdList 动态工具绑定的数据源 ID 白名单
         */
        public ScriptRunSql(ExternalDataSourceSqlExecutor sqlExecutor,
                            List<Long> allowedDataSourceIdList) {
            this.sqlExecutor = sqlExecutor;
            this.allowedDataSourceIdList = allowedDataSourceIdList;
        }

        /**
         * 在动态工具唯一绑定的数据源上执行无参数查询。
         *
         * @param sql SELECT SQL
         * @return 查询结果
         */
        public Map<String, Object> runSql(String sql) {
            return runSql(singleDataSourceId(), sql, new LinkedHashMap<String, Object>());
        }

        /**
         * 在动态工具唯一绑定的数据源上执行命名参数查询。
         *
         * @param sql 包含 :参数名 占位符的 SELECT SQL
         * @param params SQL 命名参数
         * @return 查询结果
         */
        public Map<String, Object> runSql(String sql, Map<String, Object> params) {
            return runSql(singleDataSourceId(), sql, params);
        }

        /**
         * 在指定白名单数据源上执行无参数查询。
         *
         * @param dataSourceId 数据源 ID
         * @param sql SELECT SQL
         * @return 查询结果
         */
        public Map<String, Object> runSql(Long dataSourceId, String sql) {
            return runSql(dataSourceId, sql, new LinkedHashMap<String, Object>());
        }

        /**
         * 在指定白名单数据源上执行命名参数查询。
         *
         * @param dataSourceId 数据源 ID
         * @param sql 包含 :参数名 占位符的 SELECT SQL
         * @param params SQL 命名参数
         * @return 查询结果
         */
        public Map<String, Object> runSql(Long dataSourceId, String sql, Map<String, Object> params) {
            LOGGER.warn("[MCP-DYNAMIC-TOOL] Groovy 调用 runSql，dataSourceId={}，parameterNames={}，数据源白名单={}",
                    dataSourceId, params == null ? null : params.keySet(), allowedDataSourceIdList);
            if (!containsDataSourceId(dataSourceId)) {
                LOGGER.error("[MCP-DYNAMIC-TOOL] runSql 被白名单拒绝，dataSourceId={}，数据源白名单={}",
                        dataSourceId, allowedDataSourceIdList);
                throw new IllegalArgumentException("动态 Tool 未关联数据源: " + dataSourceId);
            }
            return sqlExecutor.query(dataSourceId, sql, params, DEFAULT_LIMIT);
        }

        /**
         * 获取动态工具唯一绑定的数据源 ID。
         *
         * @return 唯一数据源 ID
         */
        private Long singleDataSourceId() {
            if (allowedDataSourceIdList == null || allowedDataSourceIdList.isEmpty()) {
                throw new IllegalArgumentException("动态 Tool 未绑定数据源");
            }
            if (allowedDataSourceIdList.size() != 1) {
                throw new IllegalArgumentException("动态 Tool 绑定了多个数据源，请在 runSql 中明确传入 dataSourceId");
            }
            return allowedDataSourceIdList.get(0);
        }

        /**
         * 判断数据源 ID 是否在动态工具白名单中。
         * 白名单 也就是当前数据库中已经提前存进去的那些数据源
         * @param dataSourceId 数据源 ID
         * @return 是否允许查询
         */
        private boolean containsDataSourceId(Long dataSourceId) {
            if (dataSourceId == null || allowedDataSourceIdList == null) {
                return false;
            }
            for (Long allowedDataSourceId : allowedDataSourceIdList) {
                if (dataSourceId.equals(allowedDataSourceId)) {
                    return true;
                }
            }
            return false;
        }
    }
}
