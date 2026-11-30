-- 企业级 AI 问答第一阶段：问答运行记录。
-- 脚本可重复执行，只新增表，不删除或重命名现有字段。
CREATE TABLE IF NOT EXISTS ai_chat_run (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    request_id VARCHAR(64) NOT NULL COMMENT '一次发送动作的幂等标识',
    trace_id VARCHAR(64) NOT NULL COMMENT '跨服务链路标识',
    session_id BIGINT NOT NULL COMMENT '所属问答会话',
    student_id BIGINT NOT NULL COMMENT '当前登录学生',
    user_message_id BIGINT NOT NULL COMMENT '本次用户消息',
    assistant_message_id BIGINT NULL COMMENT '成功后生成的完整AI消息',
    status VARCHAR(20) NOT NULL COMMENT 'PROCESSING/SUCCEEDED/FAILED/STOPPED',
    partial_content MEDIUMTEXT NULL COMMENT '失败或停止时仅供展示的部分内容',
    model VARCHAR(100) NULL COMMENT '实际使用的模型',
    route_mode VARCHAR(20) NULL COMMENT 'DIRECT/RAG/TOOL/RAG_TOOL',
    output_tokens INT NOT NULL DEFAULT 0 COMMENT '本次输出Token',
    error_code VARCHAR(50) NULL COMMENT '机器可读失败原因',
    error_message VARCHAR(500) NULL COMMENT '可展示的失败说明',
    started_at DATETIME NOT NULL,
    finished_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_ai_chat_run_request (request_id),
    KEY idx_ai_chat_run_session (session_id, created_at),
    KEY idx_ai_chat_run_student (student_id, created_at),
    KEY idx_ai_chat_run_status (status, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI问答运行记录';

CREATE TABLE IF NOT EXISTS ai_chat_reference (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    run_id BIGINT NOT NULL COMMENT '所属问答运行',
    knowledge_base_id BIGINT NOT NULL COMMENT '生成时知识库ID',
    document_id BIGINT NOT NULL COMMENT '生成时文档ID',
    document_name VARCHAR(255) NOT NULL COMMENT '生成时文档名称快照',
    node_id VARCHAR(128) NOT NULL COMMENT '向量库Node标识',
    chunk_index INT NOT NULL COMMENT '文档内Chunk序号',
    rank_no INT NOT NULL COMMENT '本轮引用排序',
    vector_score DECIMAL(12,8) NULL COMMENT '向量召回相关度',
    rerank_score DECIMAL(12,8) NULL COMMENT '重排相关度',
    header_path VARCHAR(500) NULL COMMENT '生成时标题路径快照',
    display_text MEDIUMTEXT NOT NULL COMMENT '生成时展示文本快照',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_ai_chat_reference_run_rank (run_id, rank_no),
    KEY idx_ai_chat_reference_run (run_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI回答引用快照';

CREATE TABLE IF NOT EXISTS ai_chat_session_summary (
    session_id BIGINT PRIMARY KEY COMMENT '问答会话ID',
    student_id BIGINT NOT NULL COMMENT '会话所属学生',
    summary_text MEDIUMTEXT NOT NULL COMMENT '较早成功问答的压缩摘要',
    summary_version INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本',
    summarized_run_id BIGINT NOT NULL DEFAULT 0 COMMENT '已压缩到的运行ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_ai_chat_summary_student (student_id, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI会话历史摘要';
