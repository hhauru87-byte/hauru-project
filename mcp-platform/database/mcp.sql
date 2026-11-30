-- GitHub 导出副本仅保留数据库结构，原始业务数据未上传。
/*
SQLyog Ultimate v8.32 
MySQL - 8.0.28 : Database - mcp
*********************************************************************
*/

/*!40101 SET NAMES utf8 */;

/*!40101 SET SQL_MODE=''*/;

/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
CREATE DATABASE /*!32312 IF NOT EXISTS*/`mcp` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `mcp`;

/*Table structure for table `mcp_audit_log` */

DROP TABLE IF EXISTS `mcp_audit_log`;

CREATE TABLE `mcp_audit_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `user_id` bigint DEFAULT NULL COMMENT '用户 ID',
  `user_name` varchar(64) DEFAULT NULL COMMENT '用户名',
  `tool_name` varchar(128) DEFAULT NULL COMMENT '工具名',
  `capability_type` varchar(32) NOT NULL DEFAULT 'TOOL' COMMENT '能力类型',
  `capability_name` varchar(128) DEFAULT NULL COMMENT '能力名称',
  `capability_action` varchar(32) NOT NULL DEFAULT 'CALL' COMMENT '动作',
  `request_params` text COMMENT '请求参数摘要',
  `response_summary` mediumtext COMMENT '响应摘要',
  `status` varchar(32) NOT NULL COMMENT 'SUCCESS / ERROR',
  `duration_ms` bigint DEFAULT NULL COMMENT '耗时毫秒',
  `error_message` text COMMENT '错误信息',
  PRIMARY KEY (`id`),
  KEY `idx_mcp_audit_log_create_time` (`create_time`),
  KEY `idx_mcp_audit_log_tool` (`tool_name`)
) ENGINE=InnoDB AUTO_INCREMENT=98 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MCP 调用审计日志表';

/*Data for the table `mcp_audit_log` */


/*Table structure for table `mcp_community_like` */

DROP TABLE IF EXISTS `mcp_community_like`;

CREATE TABLE `mcp_community_like` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `target_type` varchar(32) NOT NULL COMMENT '点赞对象类型：SKILL、PROMPT、RESOURCE、DYNAMIC_TOOL、BUILTIN_TOOL',
  `target_key` varchar(128) NOT NULL COMMENT '点赞对象键：数据库 ID 或内置 Tool 名称',
  `user_id` bigint NOT NULL COMMENT '点赞用户 ID',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_community_like_user_target` (`user_id`,`target_type`,`target_key`),
  KEY `idx_mcp_community_like_target` (`target_type`,`target_key`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区点赞表';

/*Data for the table `mcp_community_like` */


/*Table structure for table `mcp_data_source` */

DROP TABLE IF EXISTS `mcp_data_source`;

CREATE TABLE `mcp_data_source` (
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
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='外部数据源配置表';

/*Data for the table `mcp_data_source` */


/*Table structure for table `mcp_dynamic_tool` */

DROP TABLE IF EXISTS `mcp_dynamic_tool`;

CREATE TABLE `mcp_dynamic_tool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tool_name` varchar(128) NOT NULL COMMENT 'MCP 工具名',
  `tool_description` text NOT NULL COMMENT '工具描述',
  `input_schema` json NOT NULL COMMENT 'MCP inputSchema',
  `groovy_script` mediumtext NOT NULL COMMENT '动态工具 Groovy 脚本',
  `linked_request_keys` json NOT NULL COMMENT '允许调用的 API 配置 Key 列表',
  `linked_data_source_ids` json NOT NULL COMMENT '允许访问的数据源 ID 列表',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者用户 ID',
  `is_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `publish_status` tinyint NOT NULL DEFAULT '0' COMMENT '发布状态：0-草稿，1-已上架不公开，2-已上架公开',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_dynamic_tool_name` (`tool_name`),
  KEY `idx_mcp_dynamic_tool_creator` (`creator_id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='动态工具占位表';

/*Data for the table `mcp_dynamic_tool` */


/*Table structure for table `mcp_prompt_template` */

DROP TABLE IF EXISTS `mcp_prompt_template`;

CREATE TABLE `mcp_prompt_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `prompt_name` varchar(128) NOT NULL COMMENT 'MCP Prompt 名称',
  `title` varchar(128) NOT NULL COMMENT '展示标题',
  `description` text COMMENT 'Prompt 描述',
  `arguments_schema` json NOT NULL COMMENT 'MCP Prompt 参数定义',
  `template_content` mediumtext NOT NULL COMMENT 'Prompt 模板内容',
  `linked_tool_names` json NOT NULL COMMENT '建议使用的工具名',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者用户 ID',
  `is_enabled` tinyint NOT NULL DEFAULT '0' COMMENT '是否启用',
  `publish_status` tinyint NOT NULL DEFAULT '0' COMMENT '发布状态：0-草稿，1-已上架不公开，2-已上架公开',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_prompt_template_name` (`prompt_name`),
  KEY `idx_mcp_prompt_template_creator` (`creator_id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Prompt 模板占位表';

/*Data for the table `mcp_prompt_template` */


/*Table structure for table `mcp_request_config` */

DROP TABLE IF EXISTS `mcp_request_config`;

CREATE TABLE `mcp_request_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `request_id` varchar(32) NOT NULL COMMENT '接口唯一 ID，例如 API0000000001',
  `config_key` varchar(128) NOT NULL COMMENT '请求配置 key',
  `name` varchar(128) NOT NULL COMMENT '配置名称',
  `type` varchar(16) NOT NULL COMMENT '协议类型：HTTP、SOA、HESSIAN、MOCK',
  `method` varchar(16) DEFAULT NULL COMMENT 'HTTP 方法：GET、POST 等；MOCK 类型可为 MOCK',
  `url` text COMMENT '请求 URL',
  `headers` json DEFAULT NULL COMMENT '请求头 JSON',
  `body_template` text COMMENT '请求体模板',
  `params_default` json DEFAULT NULL COMMENT '调试及运行时默认参数 JSON',
  `connect_timeout_ms` int NOT NULL DEFAULT '5000' COMMENT '连接超时毫秒',
  `read_timeout_ms` int NOT NULL DEFAULT '15000' COMMENT '读取超时毫秒',
  `service_name` varchar(255) DEFAULT NULL COMMENT 'SOA/Hessian 服务名称',
  `method_name` varchar(255) DEFAULT NULL COMMENT 'SOA/Hessian 方法名称',
  `args_schema` json DEFAULT NULL COMMENT 'SOA/Hessian 参数 schema JSON',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者用户 ID',
  `is_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `rate_limit_per_minute` int NOT NULL DEFAULT '0' COMMENT '每分钟限流次数，0 表示不限制',
  `publish_status` tinyint NOT NULL DEFAULT '0' COMMENT '发布状态：0-草稿，1-已上架不公开，2-已上架公开',
  `description` text COMMENT '接口描述',
  `category` varchar(64) DEFAULT NULL COMMENT '接口分类',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_request_config_request_id` (`request_id`),
  UNIQUE KEY `uk_mcp_request_config_key` (`config_key`),
  KEY `idx_mcp_request_config_creator` (`creator_id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='请求配置表';

/*Data for the table `mcp_request_config` */


/*Table structure for table `mcp_resource` */

DROP TABLE IF EXISTS `mcp_resource`;

CREATE TABLE `mcp_resource` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `resource_uri` varchar(255) NOT NULL COMMENT 'MCP Resource URI',
  `name` varchar(128) NOT NULL COMMENT '资源名称',
  `description` text COMMENT '资源描述',
  `mime_type` varchar(128) NOT NULL DEFAULT 'text/markdown' COMMENT '资源 MIME 类型',
  `object_key` varchar(512) DEFAULT NULL COMMENT 'TOS 对象 key',
  `file_name` varchar(255) DEFAULT NULL COMMENT '原始文件名',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者用户 ID',
  `content_text` mediumtext COMMENT '课堂演示正文',
  `is_enabled` tinyint NOT NULL DEFAULT '0' COMMENT '是否启用',
  `publish_status` tinyint NOT NULL DEFAULT '0' COMMENT '发布状态：0-草稿，1-已上架不公开，2-已上架公开',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_resource_uri` (`resource_uri`),
  KEY `idx_mcp_resource_creator` (`creator_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MCP Resource 占位表';

/*Data for the table `mcp_resource` */


/*Table structure for table `mcp_role` */

DROP TABLE IF EXISTS `mcp_role`;

CREATE TABLE `mcp_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色主键',
  `role_code` varchar(64) NOT NULL COMMENT '角色编码',
  `role_name` varchar(64) NOT NULL COMMENT '角色名称',
  `description` varchar(255) DEFAULT NULL COMMENT '角色描述',
  `is_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MCP 角色表';

/*Data for the table `mcp_role` */


/*Table structure for table `mcp_role_prompt` */

DROP TABLE IF EXISTS `mcp_role_prompt`;

CREATE TABLE `mcp_role_prompt` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` varchar(64) NOT NULL COMMENT '角色编码',
  `prompt_name` varchar(128) NOT NULL COMMENT 'MCP Prompt 名称',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_role_prompt` (`role_code`,`prompt_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色 Prompt 权限表';

/*Data for the table `mcp_role_prompt` */

/*Table structure for table `mcp_role_resource` */

DROP TABLE IF EXISTS `mcp_role_resource`;

CREATE TABLE `mcp_role_resource` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` varchar(64) NOT NULL COMMENT '角色编码',
  `resource_uri` varchar(255) NOT NULL COMMENT 'MCP Resource URI',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_role_resource` (`role_code`,`resource_uri`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色 Resource 权限表';

/*Data for the table `mcp_role_resource` */

/*Table structure for table `mcp_role_tool` */

DROP TABLE IF EXISTS `mcp_role_tool`;

CREATE TABLE `mcp_role_tool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` varchar(64) NOT NULL COMMENT '角色编码',
  `tool_name` varchar(128) NOT NULL COMMENT 'MCP 工具名',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_role_tool` (`role_code`,`tool_name`)
) ENGINE=InnoDB AUTO_INCREMENT=73 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色工具权限表';

/*Data for the table `mcp_role_tool` */


/*Table structure for table `mcp_skill` */

DROP TABLE IF EXISTS `mcp_skill`;

CREATE TABLE `mcp_skill` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `skill_code` varchar(32) NOT NULL COMMENT 'Skill 编码，如 SKILL0000000001',
  `name` varchar(128) NOT NULL COMMENT 'Skill 名称',
  `description` text COMMENT 'Skill 描述，用于 Agent 判断何时使用',
  `category` varchar(64) DEFAULT NULL COMMENT '分类',
  `object_key` varchar(512) NOT NULL COMMENT 'TOS 中的 SKILL.md 对象 key',
  `file_name` varchar(255) DEFAULT NULL COMMENT '原始文件名',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小',
  `creator_id` bigint DEFAULT NULL COMMENT '创建者用户 ID',
  `is_enabled` tinyint NOT NULL DEFAULT '0' COMMENT '是否启用',
  `publish_status` tinyint NOT NULL DEFAULT '0' COMMENT '发布状态：0-草稿，1-已上架不公开，2-已上架公开',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_skill_code` (`skill_code`),
  KEY `idx_mcp_skill_creator` (`creator_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MCP Skill 表';

/*Data for the table `mcp_skill` */


/*Table structure for table `mcp_user` */

DROP TABLE IF EXISTS `mcp_user`;

CREATE TABLE `mcp_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  `username` varchar(64) NOT NULL COMMENT '登录用户名',
  `password_hash` varchar(100) NOT NULL COMMENT 'BCrypt 加密后的管理端登录密码',
  `display_name` varchar(64) NOT NULL COMMENT '展示名称',
  `is_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_user_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=10005 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MCP 用户表';

/*Data for the table `mcp_user` */


/*Table structure for table `mcp_user_prompt_selection` */

DROP TABLE IF EXISTS `mcp_user_prompt_selection`;

CREATE TABLE `mcp_user_prompt_selection` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `token_id` bigint NOT NULL COMMENT 'Token ID',
  `prompt_name` varchar(128) NOT NULL COMMENT 'MCP Prompt 名称',
  `is_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_mcp_prompt_selection_token` (`token_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Token Prompt 选择表';

/*Data for the table `mcp_user_prompt_selection` */


/*Table structure for table `mcp_user_resource_selection` */

DROP TABLE IF EXISTS `mcp_user_resource_selection`;

CREATE TABLE `mcp_user_resource_selection` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `token_id` bigint NOT NULL COMMENT 'Token ID',
  `resource_uri` varchar(255) NOT NULL COMMENT 'MCP Resource URI',
  `is_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_mcp_resource_selection_token` (`token_id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Token Resource 选择表';

/*Data for the table `mcp_user_resource_selection` */


/*Table structure for table `mcp_user_role` */

DROP TABLE IF EXISTS `mcp_user_role`;

CREATE TABLE `mcp_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `role_code` varchar(64) NOT NULL COMMENT '角色编码',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_user_role` (`user_id`,`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户角色关联表';

/*Data for the table `mcp_user_role` */


/*Table structure for table `mcp_user_token` */

DROP TABLE IF EXISTS `mcp_user_token`;

CREATE TABLE `mcp_user_token` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Token 主键',
  `user_id` bigint NOT NULL COMMENT '用户 ID',
  `token_name` varchar(64) NOT NULL COMMENT 'Token 名称',
  `token_hash` char(64) NOT NULL COMMENT 'Token 的 SHA-256 哈希值，用于鉴权查询',
  `token_prefix` varchar(32) NOT NULL COMMENT 'Token 展示前缀，避免泄露完整 Token',
  `permissions` json DEFAULT NULL COMMENT 'Token 权限范围',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `last_used_time` datetime DEFAULT NULL COMMENT '最后使用时间',
  `last_used_ip` varchar(64) DEFAULT NULL COMMENT '最后使用 IP',
  `is_active` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_mcp_user_token_hash` (`token_hash`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MCP Token 表';

/*Data for the table `mcp_user_token` */


/*Table structure for table `mcp_user_tool_selection` */

DROP TABLE IF EXISTS `mcp_user_tool_selection`;

CREATE TABLE `mcp_user_tool_selection` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `token_id` bigint NOT NULL COMMENT 'Token ID',
  `tool_name` varchar(128) NOT NULL COMMENT '工具名',
  `tool_type` varchar(32) NOT NULL COMMENT 'BUILTIN / DYNAMIC',
  `is_enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_mcp_tool_selection_token` (`token_id`)
) ENGINE=InnoDB AUTO_INCREMENT=224 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Token 工具选择表';

/*Data for the table `mcp_user_tool_selection` */


/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
