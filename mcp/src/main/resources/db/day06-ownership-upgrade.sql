-- Day06 用户数据隔离升级脚本。
-- 使用场景：
-- 1、现有数据库已经有 mcp_dynamic_tool 表。
-- 2、代码升级后需要区分动态 Tool 的创建者。
-- 3、执行本脚本后，历史动态 Tool 默认归属课堂演示管理员 10001。
-- 4、本脚本可以重复执行，已经存在字段或索引时不会重复添加。

DROP PROCEDURE IF EXISTS add_mcp_dynamic_tool_creator_id;

DELIMITER $$

CREATE PROCEDURE add_mcp_dynamic_tool_creator_id()
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND column_name = 'creator_id'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD COLUMN `creator_id` bigint NULL COMMENT '创建者用户 ID' AFTER `linked_data_source_ids`;
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_dynamic_tool'
          AND index_name = 'idx_mcp_dynamic_tool_creator'
    ) THEN
        ALTER TABLE `mcp_dynamic_tool`
            ADD INDEX `idx_mcp_dynamic_tool_creator` (`creator_id`);
    END IF;
END$$

DELIMITER ;

CALL add_mcp_dynamic_tool_creator_id();

DROP PROCEDURE IF EXISTS add_mcp_dynamic_tool_creator_id;

UPDATE `mcp_dynamic_tool`
SET `creator_id` = 10001
WHERE `creator_id` IS NULL;
