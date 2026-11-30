-- Day07 前后端契约综合升级脚本。
-- 使用场景：
-- 1、数据库来自较早课程代码，字段少于当前前后端代码。
-- 2、动态 Tool 缺少 creator_id，导致社区和创作空间接口报 Unknown column。
-- 3、数据源、Skill、Prompt、Resource 页面需要和当前前端字段保持一致。
-- 4、本脚本可以重复执行，已存在的表、字段和索引不会重复创建。

CREATE TABLE IF NOT EXISTS `mcp_data_source` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name` varchar(128) NOT NULL COMMENT '数据源名称',
    `datasource_key` varchar(128) NOT NULL COMMENT '数据源唯一 key',
    `db_type` varchar(16) NOT NULL COMMENT '数据库类型：MYSQL、TIDB',
    `jdbc_url` text NOT NULL COMMENT 'JDBC URL',
    `username` varchar(128) NOT NULL COMMENT '数据库用户名',
    `password_encrypted` text NOT NULL COMMENT 'AES 加密后的数据库密码',
    `extra_jdbc_props` json DEFAULT NULL COMMENT '额外 JDBC 参数 JSON',
    `description` text COMMENT '数据源说明',
    `publish_status` tinyint NOT NULL DEFAULT '0' COMMENT '发布状态：0-草稿，1-已发布',
    `last_operator_id` bigint DEFAULT NULL COMMENT '最近操作人用户 ID',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mcp_data_source_key` (`datasource_key`),
    KEY `idx_mcp_data_source_publish` (`publish_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='外部数据源配置表';

CREATE TABLE IF NOT EXISTS `mcp_skill` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
    `skill_code` varchar(32) NOT NULL COMMENT 'Skill 编码，如 SKILL0000000001',
    `name` varchar(128) NOT NULL COMMENT 'Skill 名称',
    `description` text COMMENT 'Skill 描述，用于 Agent 判断何时使用',
    `category` varchar(64) DEFAULT NULL COMMENT '分类',
    `object_key` varchar(512) NOT NULL COMMENT '对象存储中的 SKILL.md 对象 Key',
    `file_name` varchar(255) DEFAULT NULL COMMENT '原始文件名',
    `file_size` bigint DEFAULT NULL COMMENT '文件大小',
    `creator_id` bigint DEFAULT NULL COMMENT '创建者用户 ID',
    `is_enabled` tinyint NOT NULL DEFAULT '0' COMMENT '是否启用',
    `publish_status` tinyint NOT NULL DEFAULT '0' COMMENT '发布状态：0-草稿，1-已上线不公开，2-已上线公开',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_mcp_skill_code` (`skill_code`),
    KEY `idx_mcp_skill_creator` (`creator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MCP Skill 表';

DROP PROCEDURE IF EXISTS upgrade_mcp_schema_contract;

DELIMITER $$

CREATE PROCEDURE upgrade_mcp_schema_contract()
BEGIN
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

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_prompt_template'
          AND column_name = 'linked_tool_names'
    ) THEN
        ALTER TABLE `mcp_prompt_template`
            ADD COLUMN `linked_tool_names` json NULL COMMENT '建议使用的工具名' AFTER `template_content`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_prompt_template'
          AND column_name = 'creator_id'
    ) THEN
        ALTER TABLE `mcp_prompt_template`
            ADD COLUMN `creator_id` bigint NULL COMMENT '创建者用户 ID' AFTER `linked_tool_names`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_prompt_template'
          AND column_name = 'publish_status'
    ) THEN
        ALTER TABLE `mcp_prompt_template`
            ADD COLUMN `publish_status` tinyint NOT NULL DEFAULT 0 COMMENT '发布状态：0-草稿，1-已上线不公开，2-已上线公开' AFTER `is_enabled`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_resource'
          AND column_name = 'name'
    ) THEN
        ALTER TABLE `mcp_resource`
            ADD COLUMN `name` varchar(128) NULL COMMENT '资源名称' AFTER `resource_uri`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_resource'
          AND column_name = 'mime_type'
    ) THEN
        ALTER TABLE `mcp_resource`
            ADD COLUMN `mime_type` varchar(128) NOT NULL DEFAULT 'text/markdown' COMMENT '资源类型' AFTER `description`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_resource'
          AND column_name = 'object_key'
    ) THEN
        ALTER TABLE `mcp_resource`
            ADD COLUMN `object_key` varchar(512) NULL COMMENT '对象存储 Key' AFTER `mime_type`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_resource'
          AND column_name = 'file_name'
    ) THEN
        ALTER TABLE `mcp_resource`
            ADD COLUMN `file_name` varchar(255) NULL COMMENT '原始文件名' AFTER `object_key`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_resource'
          AND column_name = 'file_size'
    ) THEN
        ALTER TABLE `mcp_resource`
            ADD COLUMN `file_size` bigint NULL COMMENT '文件大小' AFTER `file_name`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_resource'
          AND column_name = 'creator_id'
    ) THEN
        ALTER TABLE `mcp_resource`
            ADD COLUMN `creator_id` bigint NULL COMMENT '创建者用户 ID' AFTER `file_size`;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'mcp_resource'
          AND column_name = 'publish_status'
    ) THEN
        ALTER TABLE `mcp_resource`
            ADD COLUMN `publish_status` tinyint NOT NULL DEFAULT 0 COMMENT '发布状态：0-草稿，1-已上线不公开，2-已上线公开' AFTER `is_enabled`;
    END IF;
END$$

DELIMITER ;

CALL upgrade_mcp_schema_contract();

DROP PROCEDURE IF EXISTS upgrade_mcp_schema_contract;

UPDATE `mcp_dynamic_tool`
SET `creator_id` = 10001
WHERE `creator_id` IS NULL;

UPDATE `mcp_prompt_template`
SET `linked_tool_names` = JSON_ARRAY()
WHERE `linked_tool_names` IS NULL;

UPDATE `mcp_prompt_template`
SET `creator_id` = 10001
WHERE `creator_id` IS NULL;

UPDATE `mcp_resource`
SET `name` = COALESCE(`name`, `resource_uri`)
WHERE `name` IS NULL;

UPDATE `mcp_resource`
SET `object_key` = COALESCE(`object_key`, `resource_uri`)
WHERE `object_key` IS NULL;

UPDATE `mcp_resource`
SET `creator_id` = 10001
WHERE `creator_id` IS NULL;
