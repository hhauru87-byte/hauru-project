-- 单日课表类型调整权限。
-- 可重复执行：权限编码唯一，角色关系使用 INSERT IGNORE。
START TRANSACTION;

SET @class_menu_id = (
    SELECT id FROM sys_permission WHERE permission_code = 'campus:class' LIMIT 1
);

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @class_menu_id, 'campus:class-schedule:adjust', '调整单日课表', 'API',
       'PUT /yq-admin/api/classes/{id}/schedules/{scheduleDate}', 2124,
       '修改某天课表类型并自动前移或后移后续课程', 'ACTIVE', NOW(), NOW()
WHERE @class_menu_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM sys_permission WHERE permission_code = 'campus:class-schedule:adjust'
  );

INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT role.id, permission.id, NOW()
FROM sys_role role
JOIN sys_permission permission
  ON permission.permission_code = 'campus:class-schedule:adjust'
WHERE role.role_code = 'SUPER_ADMIN';

COMMIT;
