-- 校区管理 RESTful CRUD 权限初始化。
-- 脚本可重复执行：权限编码唯一，角色关系使用 INSERT IGNORE 防止重复。
START TRANSACTION;

SET @campus_menu_id = (
    SELECT id FROM sys_permission WHERE permission_code = 'campus:campus' LIMIT 1
);

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @campus_menu_id, 'campus:campus:list', '查询校区列表', 'API',
       'GET /yq-admin/api/campuses', 2001, '分页查询校区资料', 'ACTIVE', NOW(), NOW()
WHERE @campus_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:campus:list');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @campus_menu_id, 'campus:campus:detail', '查询校区详情', 'API',
       'GET /yq-admin/api/campuses/{id}', 2002, '根据 ID 查询校区详情', 'ACTIVE', NOW(), NOW()
WHERE @campus_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:campus:detail');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @campus_menu_id, 'campus:campus:create', '新增校区', 'API',
       'POST /yq-admin/api/campuses', 2003, '创建校区基础资料', 'ACTIVE', NOW(), NOW()
WHERE @campus_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:campus:create');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @campus_menu_id, 'campus:campus:update', '修改校区', 'API',
       'PUT /yq-admin/api/campuses/{id}', 2004, '修改校区地点和负责人资料', 'ACTIVE', NOW(), NOW()
WHERE @campus_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:campus:update');

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT @campus_menu_id, 'campus:campus:delete', '删除校区', 'API',
       'DELETE /yq-admin/api/campuses/{id}', 2005, '删除未被业务数据引用的校区', 'ACTIVE', NOW(), NOW()
WHERE @campus_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'campus:campus:delete');

-- 超级管理员虽然具有鉴权旁路，仍保存显式关系，方便角色管理页面完整回显。
INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT role.id, permission.id, NOW()
FROM sys_role role
JOIN sys_permission permission
  ON permission.permission_code IN (
      'campus:campus:list', 'campus:campus:detail', 'campus:campus:create',
      'campus:campus:update', 'campus:campus:delete'
  )
WHERE role.role_code = 'SUPER_ADMIN';

COMMIT;
