-- Day04：班级作业发布、答案发布、文件预签名与动态目录权限。
-- 可重复执行；超级管理员自动获得新接口权限，普通角色由角色管理页面按需分配。
START TRANSACTION;

SET @homework_menu_id = (
    SELECT id FROM sys_permission WHERE permission_code = 'campus:homework' LIMIT 1
);

-- 修正早期占位菜单说明，目录本身仍保持原有 ID 和层级关系。
UPDATE sys_permission
SET permission_name = '作业管理',
    description = '按班级正常上课日发布作业和答案，文件通过预签名直传TOS',
    status = 'ACTIVE', updated_at = NOW()
WHERE id = @homework_menu_id;

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT seed.parent_id, seed.permission_code, seed.permission_name, 'API', seed.api_path,
       seed.sort_num, seed.description, 'ACTIVE', NOW(), NOW()
FROM (
    SELECT @homework_menu_id parent_id, 'campus:homework:list' permission_code,
           '查询作业列表' permission_name,
           'GET /yq-admin/api/homeworks|GET /yq-admin/api/upload/presign-download' api_path,
           2071 sort_num, '分页查询作业并获取正文或答案下载地址' description
    UNION ALL SELECT @homework_menu_id, 'campus:homework:detail',
           '查询作业详情', 'GET /yq-admin/api/homeworks/{id}',
           2072, '查询班级、课程、文件与提交统计详情'
    UNION ALL SELECT @homework_menu_id, 'campus:homework:options',
           '查询作业班级选项', 'GET /yq-admin/api/homeworks/options',
           2073, '查询班级并携带课程、校区和正常课表范围'
    UNION ALL SELECT @homework_menu_id, 'campus:homework:prepare',
           '校验作业发布日期',
           'GET /yq-admin/api/homeworks/available-lessons|GET /yq-admin/api/homeworks/prepare',
           2074, '只允许选择班级课表中的正常上课日'
    UNION ALL SELECT @homework_menu_id, 'campus:homework:create',
           '发布班级作业',
           'POST /yq-admin/api/homeworks|POST /yq-admin/api/upload/presign-upload',
           2075, '上传作业正文并按班级正常上课日发布'
    UNION ALL SELECT @homework_menu_id, 'campus:homework:answer',
           '发布作业答案',
           'PUT /yq-admin/api/homeworks/{id}/answer|POST /yq-admin/api/upload/presign-upload',
           2076, '上传或替换答案，并设置学生端可见状态'
    UNION ALL SELECT @homework_menu_id, 'campus:homework:delete',
           '删除作业', 'DELETE /yq-admin/api/homeworks/{id}',
           2077, '仅允许删除没有学生提交记录的作业'
) seed
WHERE seed.parent_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM sys_permission permission
      WHERE permission.permission_code = seed.permission_code
  );

INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT role.id, permission.id, NOW()
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'campus:homework:list', 'campus:homework:detail', 'campus:homework:options',
    'campus:homework:prepare', 'campus:homework:create', 'campus:homework:answer',
    'campus:homework:delete'
)
WHERE role.role_code = 'SUPER_ADMIN';

COMMIT;
