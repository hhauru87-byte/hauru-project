-- Day05 数据源只读查询能力升级脚本。
-- 使用场景：数据库已经保留 Day02 到 Day04 的数据，只需要给课堂演示角色和 Token 增加数据源工具权限。
-- 本脚本不会修改已有业务数据，可以重复执行。

INSERT INTO `mcp_role_tool` (`role_code`, `tool_name`)
SELECT 'ADMIN', 'list_data_sources'
WHERE NOT EXISTS (
    SELECT 1 FROM `mcp_role_tool`
    WHERE `role_code` = 'ADMIN' AND `tool_name` = 'list_data_sources'
);

INSERT INTO `mcp_role_tool` (`role_code`, `tool_name`)
SELECT 'ADMIN', 'query_data_source'
WHERE NOT EXISTS (
    SELECT 1 FROM `mcp_role_tool`
    WHERE `role_code` = 'ADMIN' AND `tool_name` = 'query_data_source'
);

INSERT INTO `mcp_user_tool_selection` (`token_id`, `tool_name`, `tool_type`, `is_enabled`)
SELECT 1, 'list_data_sources', 'BUILTIN', 1
WHERE EXISTS (
    SELECT 1 FROM `mcp_user_token` WHERE `id` = 1
)
AND NOT EXISTS (
    SELECT 1 FROM `mcp_user_tool_selection`
    WHERE `token_id` = 1 AND `tool_name` = 'list_data_sources'
);

INSERT INTO `mcp_user_tool_selection` (`token_id`, `tool_name`, `tool_type`, `is_enabled`)
SELECT 1, 'query_data_source', 'BUILTIN', 1
WHERE EXISTS (
    SELECT 1 FROM `mcp_user_token` WHERE `id` = 1
)
AND NOT EXISTS (
    SELECT 1 FROM `mcp_user_tool_selection`
    WHERE `token_id` = 1 AND `tool_name` = 'query_data_source'
);
