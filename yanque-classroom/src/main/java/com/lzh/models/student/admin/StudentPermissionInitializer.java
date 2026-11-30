package com.lzh.models.student.admin;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** 幂等创建学生管理动态菜单与接口权限。 */
@Component
public class StudentPermissionInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    public StudentPermissionInitializer(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Override public void run(ApplicationArguments args) {
        insert(0L, "student", "学生管理", "MENU", null, 50);
        Long root = id("student");
        insert(root, "student:management", "学生档案", "MENU", null, 1);
        Long menu = id("student:management");
        insert(menu, "student:management:read", "查询学生档案与可选班级", "API", "GET /api/students/**", 1);
        insert(menu, "student:management:assign-class", "手动分配学生班级", "API", "PUT /api/students/{id}/class", 2);
        insert(menu, "student:management:write", "启停学生账号", "API", "PUT /api/students/{id}/status", 3);
    }
    private void insert(Long parent, String code, String name, String type, String path, int sort) {
        jdbc.update("""
                insert into sys_permission(parent_id,permission_code,permission_name,permission_type,api_path,
                                           sort_num,description,status,created_at,updated_at)
                select ?,?,?,?,?,?,'学生管理模块自动初始化','ENABLED',now(),now()
                where not exists(select 1 from sys_permission where permission_code=?)
                """, parent, code, name, type, path, sort, code);
    }
    private Long id(String code) { return jdbc.queryForObject("select id from sys_permission where permission_code=?", Long.class, code); }
}
