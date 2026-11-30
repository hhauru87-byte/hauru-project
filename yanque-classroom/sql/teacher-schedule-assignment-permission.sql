-- 老师课表“按班级日期分配讲师”增量权限。
--
-- 脚本可重复执行；SUPER_ADMIN 本身会被后端直接放行，这里仍同步角色权限关系，
-- 便于角色管理页面完整展示该权限。

START TRANSACTION;

SELECT id INTO @teacher_schedule_menu_id
FROM sys_permission
WHERE permission_code = 'campus:teacher-schedule';

INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@teacher_schedule_menu_id, 'campus:teacher-schedule:assign', '分配课程讲师', 'API',
 'PUT /yq-admin/api/classes/{id}/schedules/{scheduleDate}/teacher', 2042,
 '给已生成的班级上课日程分配或改派讲师', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    sort_num = VALUES(sort_num),
    description = VALUES(description),
    status = VALUES(status);

SELECT id INTO @super_admin_role_id FROM sys_role WHERE role_code = 'SUPER_ADMIN';
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT @super_admin_role_id, permission.id
FROM sys_permission permission
WHERE permission.permission_code = 'campus:teacher-schedule:assign'
  AND @super_admin_role_id IS NOT NULL
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

COMMIT;
