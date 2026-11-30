package com.lzh.models.knowledge;

import org.springframework.boot.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 幂等初始化知识库业务表与动态权限。
 * 只创建本模块需要的两张表，不修改已有业务表字段。
 */
@Component
@Order(100)
public class KnowledgeModuleInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    public KnowledgeModuleInitializer(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("""
                create table if not exists knowledge_base(
                    id bigint primary key auto_increment,
                    knowledge_base_name varchar(100) not null,
                    description varchar(500) null,
                    status varchar(20) not null default 'ACTIVE',
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    unique key uk_knowledge_base_name(knowledge_base_name),
                    key idx_knowledge_base_status(status)
                ) engine=InnoDB default charset=utf8mb4 comment='AI知识库'
                """);
        jdbc.execute("""
                create table if not exists knowledge_document(
                    id bigint primary key auto_increment,
                    knowledge_base_id bigint not null,
                    document_name varchar(255) not null,
                    object_key varchar(500) not null,
                    file_size bigint not null,
                    version int not null default 1,
                    index_status varchar(20) not null default 'PENDING',
                    chunk_count int not null default 0,
                    vector_dim int null,
                    error_message varchar(500) null,
                    indexed_at datetime null,
                    created_at datetime not null default current_timestamp,
                    updated_at datetime not null default current_timestamp on update current_timestamp,
                    unique key uk_knowledge_document_object_key(object_key),
                    key idx_knowledge_document_kb(knowledge_base_id),
                    key idx_knowledge_document_status(index_status),
                    constraint fk_knowledge_document_base foreign key(knowledge_base_id) references knowledge_base(id)
                ) engine=InnoDB default charset=utf8mb4 comment='AI知识库文档'
                """);

        // 现有 sys_permission 约定根节点 parent_id=0，字段本身不允许 NULL。
        insert(0L, "knowledge", "AI知识库", "MENU", null, 60);
        Long rootId = id("knowledge");
        insert(rootId, "knowledge:management", "知识库管理", "MENU", null, 1);
        Long menuId = id("knowledge:management");
        insert(menuId, "knowledge:base:read", "查询知识库", "API", "GET /api/knowledgeBases", 1);
        insert(menuId, "knowledge:base:write", "维护知识库", "API", "POST|PUT /api/knowledgeBases", 2);
        insert(menuId, "knowledge:base:delete", "删除知识库", "API", "DELETE /api/knowledgeBases/{id}", 3);
        insert(menuId, "knowledge:document:read", "查询知识库文档", "API", "GET /api/knowledgeDocuments", 4);
        insert(menuId, "knowledge:document:index", "上传并索引文档", "API", "POST /api/knowledgeBases/{id}/documents/index", 5);
        insert(menuId, "knowledge:document:delete", "删除知识库文档", "API", "DELETE /api/knowledgeDocuments/{id}", 6);
        insert(rootId, "knowledge:search", "知识库检索", "MENU", null, 2);
        Long searchMenuId = id("knowledge:search");
        insert(searchMenuId, "knowledge:search:execute", "执行知识库检索", "API", "POST /api/knowledgeSearch/search", 1);
    }

    private void insert(Long parentId, String code, String name, String type, String path, int sort) {
        jdbc.update("""
                insert into sys_permission(parent_id,permission_code,permission_name,permission_type,api_path,
                                           sort_num,description,status,created_at,updated_at)
                select ?,?,?,?,?,?,'AI知识库模块自动初始化','ENABLED',now(),now()
                where not exists(select 1 from sys_permission where permission_code=?)
                """, parentId, code, name, type, path, sort, code);
    }

    private Long id(String code) {
        return jdbc.queryForObject("select id from sys_permission where permission_code=?", Long.class, code);
    }
}
