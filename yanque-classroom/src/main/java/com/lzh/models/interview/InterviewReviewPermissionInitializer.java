package com.lzh.models.interview;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 清理旧版本曾向管理端开放的面试复盘权限。
 *
 * <p>模拟面试是学生个人自测能力，管理端不再拥有菜单或 API；这里保留幂等清理，
 * 确保已经运行过旧初始化器的数据库不会继续在权限目录中显示遗留节点。</p>
 */
@Component
public class InterviewReviewPermissionInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public InterviewReviewPermissionInitializer(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbc.update("""
                delete from sys_role_permission where permission_id in (
                    select id from sys_permission where permission_code in (
                        'interview:review:read','interview:review:retry','interview:review','interview'
                    )
                )
                """);
        jdbc.update("delete from sys_permission where permission_code in ('interview:review:read','interview:review:retry')");
        jdbc.update("delete from sys_permission where permission_code='interview:review'");
        jdbc.update("delete from sys_permission where permission_code='interview'");
    }
}
