package com.lzh.models.prompt;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import com.lzh.models.system.service.UserAccessService;

/** 幂等创建提示词两张业务表，并补充系统管理下的动态权限目录。 */
@Component
@Order(110)
public class PromptModuleInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final UserAccessService userAccessService;
    public PromptModuleInitializer(JdbcTemplate jdbc, UserAccessService userAccessService) {
        this.jdbc = jdbc;
        this.userAccessService = userAccessService;
    }

    @Override public void run(ApplicationArguments args) {
        jdbc.execute("""
                create table if not exists prompt_template(
                    id bigint primary key auto_increment, code varchar(100) not null comment '稳定业务编码',
                    name varchar(100) not null comment '提示词名称', agent_code varchar(100) not null comment '所属Agent',
                    description varchar(500) null comment '使用场景说明', status varchar(20) not null comment 'ENABLED/DISABLED',
                    active_version_id bigint null comment '当前发布版本', create_by bigint null, create_time datetime not null,
                    update_by bigint null, update_time datetime not null, unique key uk_prompt_template_code(code),
                    key idx_prompt_template_agent(agent_code), key idx_prompt_template_status(status)
                ) engine=InnoDB default charset=utf8mb4 comment='提示词模板'
                """);
        jdbc.execute("""
                create table if not exists prompt_template_version(
                    id bigint primary key auto_increment, template_id bigint not null comment '所属模板ID',
                    version_no int not null comment '版本号', content text not null comment '提示词正文',
                    variables json null comment '变量定义', change_note varchar(500) null comment '修改说明',
                    create_by bigint null, create_time datetime not null, update_time datetime not null,
                    unique key uk_prompt_template_version(template_id,version_no), key idx_prompt_version_template(template_id),
                    constraint fk_prompt_version_template foreign key(template_id) references prompt_template(id) on delete cascade
                ) engine=InnoDB default charset=utf8mb4 comment='提示词模板版本'
                """);
        ensureDefaultStudentPrompt();
        Long knowledgeId = permissionId("knowledge");

        // 将上一版错误挂在“系统管理”下的权限原地迁移，保留权限 ID 和角色关联关系。
        migrateCode("system:prompt", "knowledge:prompt");
        migrateCode("system:prompt:read", "knowledge:prompt:read");
        migrateCode("system:prompt:write", "knowledge:prompt:write");
        migrateCode("system:prompt:publish", "knowledge:prompt:publish");
        migrateCode("system:prompt:delete", "knowledge:prompt:delete");

        insert(knowledgeId, "knowledge:prompt", "提示词管理", "MENU", null, 3);
        Long menuId = permissionId("knowledge:prompt");
        jdbc.update("update sys_permission set parent_id=?,sort_num=3,updated_at=now() where id=?", knowledgeId, menuId);
        insert(menuId, "knowledge:prompt:read", "查询提示词与版本", "API", "GET /api/promptTemplates", 1);
        insert(menuId, "knowledge:prompt:write", "维护提示词与新版本", "API", "POST|PUT /api/promptTemplates", 2);
        insert(menuId, "knowledge:prompt:publish", "发布或回滚提示词", "API", "PUT /api/promptTemplates/{id}/activeVersion", 3);
        insert(menuId, "knowledge:prompt:delete", "删除未发布提示词", "API", "DELETE /api/promptTemplates/{id}", 4);

        // 权限编码已变化，清除受影响用户的旧 Redis 权限快照。
        evictPermissionCache(menuId);
        evictPermissionCache(permissionId("knowledge:prompt:read"));
        evictPermissionCache(permissionId("knowledge:prompt:write"));
        evictPermissionCache(permissionId("knowledge:prompt:publish"));
        evictPermissionCache(permissionId("knowledge:prompt:delete"));
    }

    private void insert(Long parentId, String code, String name, String type, String path, int sort) {
        jdbc.update("""
                insert into sys_permission(parent_id,permission_code,permission_name,permission_type,api_path,
                                           sort_num,description,status,created_at,updated_at)
                select ?,?,?,?,?,?,'提示词管理模块自动初始化','ENABLED',now(),now()
                where not exists(select 1 from sys_permission where permission_code=?)
                """, parentId, code, name, type, path, sort, code);
    }
    private Long permissionId(String code) {
        return jdbc.queryForObject("select id from sys_permission where permission_code=?", Long.class, code);
    }

    /**
     * 仅在系统从未创建该编码时补一份可直接使用的学生问答模板。
     * 管理员后续创建版本、发布或回滚时不会被启动脚本覆盖。
     */
    private void ensureDefaultStudentPrompt() {
        Integer count = jdbc.queryForObject(
                "select count(*) from prompt_template where code='student_chat_system'",
                Integer.class);
        if (count != null && count > 0) return;

        jdbc.update("""
                insert into prompt_template(code,name,agent_code,description,status,
                                            active_version_id,create_by,create_time,update_by,update_time)
                values('student_chat_system','学生AI问答系统提示词','student_chat',
                       '控制学生端普通问答、RAG回答和工具调用行为','ENABLED',
                       null,null,now(),null,now())
                """);
        Long templateId = jdbc.queryForObject(
                "select id from prompt_template where code='student_chat_system'",
                Long.class);
        jdbc.update("""
                insert into prompt_template_version(template_id,version_no,content,variables,
                                                    change_note,create_by,create_time,update_time)
                values(?,1,?,?,'系统初始化默认版本',null,now(),now())
                """, templateId,
                "你是燕雀教育平台耐心、准确的AI课程助教。当前日期是{{current_date}}。"
                        + "涉及学生实时课表时必须使用工具，不得猜测；"
                        + "知识库有可靠资料时依据资料回答，普通问题应正常回答。",
                "[\"current_date\"]");
        Long versionId = jdbc.queryForObject("""
                select id from prompt_template_version where template_id=? and version_no=1
                """, Long.class, templateId);
        jdbc.update("update prompt_template set active_version_id=? where id=?",
                versionId, templateId);
    }

    /** 只在新编码尚不存在时原地改名，避免破坏 sys_role_permission 中已有的权限 ID。 */
    private void migrateCode(String oldCode, String newCode) {
        jdbc.update("""
                update sys_permission set permission_code=?,updated_at=now()
                where permission_code=?
                  and not exists(select 1 from (select permission_code from sys_permission) p where p.permission_code=?)
                """, newCode, oldCode, newCode);
    }

    /** Redis 不可用时不阻断项目启动，权限缓存仍会在 TTL 到期后自动刷新。 */
    private void evictPermissionCache(Long permissionId) {
        try {
            userAccessService.evictPermissionUsersAccessCache(permissionId);
        } catch (RuntimeException ignored) {
            // 初始化的主目标是数据库结构和权限迁移，缓存清理失败不能使整个应用退出。
        }
    }
}
