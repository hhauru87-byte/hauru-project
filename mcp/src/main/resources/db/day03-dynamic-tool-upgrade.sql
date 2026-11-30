-- Day03 动态工具表升级脚本。
-- 使用场景：
-- 1、数据库来自较早课程代码，mcp_dynamic_tool 表缺少动态工具创作字段。
-- 2、查询动态工具时出现 Unknown column 'groovy_script' 等错误。
-- 3、本脚本可以重复执行，不会重复添加已经存在的字段和索引。

DROP PROCEDURE IF EXISTS upgrade_mcp_dynamic_tool;

DELIMITER $$

CREATE PROCEDURE upgrade_mcp_dynamic_tool()
BEGIN
    -- 1、补充动态工具执行脚本字段。
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND column_name = 'groovy_script'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD COLUMN `groovy_script` mediumtext NULL COMMENT '动态工具 Groovy 脚本' AFTER `input_schema`;
    END IF;

    -- 2、补充动态工具允许调用的 API 配置字段。
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND column_name = 'linked_request_keys'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD COLUMN `linked_request_keys` json NULL COMMENT '允许调用的 API 配置 Key 列表' AFTER `groovy_script`;
    END IF;

    -- 3、补充动态工具允许访问的数据源字段。
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND column_name = 'linked_data_source_ids'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD COLUMN `linked_data_source_ids` json NULL COMMENT '允许访问的数据源 ID 列表' AFTER `linked_request_keys`;
    END IF;

    -- 4、补充创建者字段和查询索引。
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND column_name = 'creator_id'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD COLUMN `creator_id` bigint NULL COMMENT '创建者用户 ID' AFTER `linked_data_source_ids`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND index_name = 'idx_mcp_dynamic_tool_creator'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD INDEX `idx_mcp_dynamic_tool_creator` (`creator_id`);
    END IF;

    -- 5、补充动态工具发布状态字段。
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND column_name = 'publish_status'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD COLUMN `publish_status` tinyint NOT NULL DEFAULT 0 COMMENT '发布状态：0-草稿，1-已上架不公开，2-已上架公开' AFTER `is_enabled`;
    END IF;
END$$

DELIMITER ;

CALL upgrade_mcp_dynamic_tool();

DROP PROCEDURE IF EXISTS upgrade_mcp_dynamic_tool;

-- 6、为历史动态工具填充当前代码所需的默认值。
UPDATE `mcp_dynamic_tool`
SET `groovy_script` = 'return [message: "当前工具还没有配置 Groovy 脚本", params: params]'
WHERE `groovy_script` IS NULL;

UPDATE `mcp_dynamic_tool`
SET `linked_request_keys` = JSON_ARRAY()
WHERE `linked_request_keys` IS NULL;

UPDATE `mcp_dynamic_tool`
SET `linked_data_source_ids` = JSON_ARRAY()
WHERE `linked_data_source_ids` IS NULL;

UPDATE `mcp_dynamic_tool`
SET `creator_id` = 10001
WHERE `creator_id` IS NULL;

-- 7、历史数据填充完毕后，将业务必填字段改为非空。
ALTER TABLE `mcp_dynamic_tool`
    MODIFY COLUMN `groovy_script` mediumtext NOT NULL COMMENT '动态工具 Groovy 脚本',
    MODIFY COLUMN `linked_request_keys` json NOT NULL COMMENT '允许调用的 API 配置 Key 列表',
    MODIFY COLUMN `linked_data_source_ids` json NOT NULL COMMENT '允许访问的数据源 ID 列表';
