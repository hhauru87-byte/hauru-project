package com.lzh.models.aichat;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** 启动时幂等创建企业级问答运行表，不修改已有会话表和消息表字段。 */
@Component
@Order(120)
public class AiChatModuleInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public AiChatModuleInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("""
                create table if not exists ai_chat_run(
                    id bigint primary key auto_increment,
                    request_id varchar(64) not null comment '一次发送动作的幂等标识',
                    trace_id varchar(64) not null comment '跨服务链路标识',
                    session_id bigint not null comment '所属问答会话',
                    student_id bigint not null comment '当前登录学生',
                    user_message_id bigint not null comment '本次用户消息',
                    assistant_message_id bigint null comment '成功后生成的完整AI消息',
                    status varchar(20) not null comment 'PROCESSING/SUCCEEDED/FAILED/STOPPED',
                    partial_content mediumtext null comment '失败或停止时仅供展示的部分内容',
                    model varchar(100) null comment '实际使用的模型',
                    output_tokens int not null default 0 comment '本次输出Token',
                    error_code varchar(50) null comment '机器可读失败原因',
                    error_message varchar(500) null comment '可展示的失败说明',
                    started_at datetime not null,
                    finished_at datetime null,
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    unique key uk_ai_chat_run_request(request_id),
                    key idx_ai_chat_run_session(session_id, created_at),
                    key idx_ai_chat_run_student(student_id, created_at),
                    key idx_ai_chat_run_status(status, updated_at)
                ) engine=InnoDB default charset=utf8mb4 comment='AI问答运行记录'
                """);
        ensureColumn("ai_chat_run", "route_mode",
                "varchar(20) null comment 'DIRECT/RAG/TOOL/RAG_TOOL'");
        jdbc.execute("""
                create table if not exists ai_chat_reference(
                    id bigint primary key auto_increment,
                    run_id bigint not null comment '所属问答运行',
                    knowledge_base_id bigint not null comment '生成时知识库ID',
                    document_id bigint not null comment '生成时文档ID',
                    document_name varchar(255) not null comment '生成时文档名称快照',
                    node_id varchar(128) not null comment '向量库Node标识',
                    chunk_index int not null comment '文档内Chunk序号',
                    rank_no int not null comment '本轮引用排序',
                    vector_score decimal(12,8) null comment '向量召回相关度',
                    rerank_score decimal(12,8) null comment '重排相关度',
                    header_path varchar(500) null comment '生成时标题路径快照',
                    display_text mediumtext not null comment '生成时展示文本快照',
                    created_at datetime not null default current_timestamp,
                    unique key uk_ai_chat_reference_run_rank(run_id, rank_no),
                    key idx_ai_chat_reference_run(run_id)
                ) engine=InnoDB default charset=utf8mb4 comment='AI回答引用快照'
                """);
        jdbc.execute("""
                create table if not exists ai_chat_session_summary(
                    session_id bigint primary key comment '问答会话ID',
                    student_id bigint not null comment '会话所属学生',
                    summary_text mediumtext not null comment '较早成功问答的压缩摘要',
                    summary_version int not null default 1 comment '乐观锁版本',
                    summarized_run_id bigint not null default 0 comment '已压缩到的运行ID',
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    key idx_ai_chat_summary_student(student_id, updated_at)
                ) engine=InnoDB default charset=utf8mb4 comment='AI会话历史摘要'
                """);
    }

    /** 字段升级先查元数据，避免每次启动重复执行 ALTER TABLE。 */
    private void ensureColumn(String table, String column, String definition) {
        Integer count = jdbc.queryForObject("""
                select count(*) from information_schema.columns
                where table_schema=database() and table_name=? and column_name=?
                """, Integer.class, table, column);
        if (count != null && count == 0) {
            jdbc.execute("alter table " + table + " add column " + column + " " + definition);
        }
    }
}
