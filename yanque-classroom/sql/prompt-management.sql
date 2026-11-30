-- Day08 提示词管理；与 PromptModuleInitializer 保持一致。
CREATE TABLE IF NOT EXISTS prompt_template (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(100) NOT NULL, name VARCHAR(100) NOT NULL,
 agent_code VARCHAR(100) NOT NULL, description VARCHAR(500), status VARCHAR(20) NOT NULL,
 active_version_id BIGINT, create_by BIGINT, create_time DATETIME NOT NULL,
 update_by BIGINT, update_time DATETIME NOT NULL, UNIQUE KEY uk_prompt_template_code(code),
 KEY idx_prompt_template_agent(agent_code), KEY idx_prompt_template_status(status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='提示词模板';
CREATE TABLE IF NOT EXISTS prompt_template_version (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, template_id BIGINT NOT NULL, version_no INT NOT NULL,
 content TEXT NOT NULL, variables JSON, change_note VARCHAR(500), create_by BIGINT,
 create_time DATETIME NOT NULL, update_time DATETIME NOT NULL,
 UNIQUE KEY uk_prompt_template_version(template_id,version_no), KEY idx_prompt_version_template(template_id),
 CONSTRAINT fk_prompt_version_template FOREIGN KEY(template_id) REFERENCES prompt_template(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='提示词模板版本';
