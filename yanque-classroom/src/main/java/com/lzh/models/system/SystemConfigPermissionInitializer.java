package com.lzh.models.system;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** 幂等补充“系统管理 / 动态配置”菜单和 RESTful 接口权限。 */
@Component
public class SystemConfigPermissionInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public SystemConfigPermissionInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        Long systemId = permissionId("system");
        insert(systemId, "system:config", "动态配置", "MENU", null, 4);
        Long menuId = permissionId("system:config");
        insert(menuId, "system:config:list", "查询动态配置", "API", "GET /api/configs", 1);
        insert(menuId, "system:config:detail", "查询配置详情", "API", "GET /api/configs/{id}", 2);
        insert(menuId, "system:config:create", "新增动态配置", "API", "POST /api/configs", 3);
        insert(menuId, "system:config:update", "修改动态配置", "API", "PUT /api/configs/{id}", 4);
        insert(menuId, "system:config:delete", "删除动态配置", "API", "DELETE /api/configs/{id}", 5);
    }

    private void insert(Long parentId, String code, String name, String type, String path, int sort) {
        jdbc.update("""
                insert into sys_permission(parent_id,permission_code,permission_name,permission_type,api_path,
                                           sort_num,description,status,created_at,updated_at)
                select ?,?,?,?,?,?,'动态配置模块自动初始化','ENABLED',now(),now()
                where not exists(select 1 from sys_permission where permission_code=?)
                """, parentId, code, name, type, path, sort, code);
    }

    private Long permissionId(String code) {
        return jdbc.queryForObject("select id from sys_permission where permission_code=?", Long.class, code);
    }
}
