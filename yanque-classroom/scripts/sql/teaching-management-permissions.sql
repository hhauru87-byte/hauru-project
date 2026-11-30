-- 课表管理、老师课表和值班管理新增 REST 接口权限。
-- 可重复执行：权限编码和超级管理员关系均使用去重写入。
START TRANSACTION;

SET @schedule_menu_id = (SELECT id FROM sys_permission WHERE permission_code = 'campus:schedule' LIMIT 1);
SET @teacher_schedule_menu_id = (SELECT id FROM sys_permission WHERE permission_code = 'campus:teacher-schedule' LIMIT 1);
SET @duty_menu_id = (SELECT id FROM sys_permission WHERE permission_code = 'campus:duty' LIMIT 1);

INSERT INTO sys_permission
    (parent_id, permission_code, permission_name, permission_type, api_path,
     sort_num, description, status, created_at, updated_at)
SELECT seed.parent_id, seed.permission_code, seed.permission_name, 'API', seed.api_path,
       seed.sort_num, seed.description, 'ACTIVE', NOW(), NOW()
FROM (
    SELECT @schedule_menu_id parent_id, 'campus:schedule:detail' permission_code,
           '查询单日课表详情' permission_name,
           'GET /yq-admin/api/classes/{id}/schedules/{scheduleDate}' api_path,
           2201 sort_num, '点击日历日期查询当天课程详情' description
    UNION ALL SELECT @schedule_menu_id, 'campus:schedule:temporary', '临时加课',
           'POST /yq-admin/api/classes/{id}/schedules/{scheduleDate}/temporary-lessons',
           2202, '插入临时课程并动态顺延原课程'
    UNION ALL SELECT @teacher_schedule_menu_id, 'campus:teacher-schedule:list', '查询老师课表',
           'GET /yq-admin/api/teacher-schedules', 2211, '按最多45天日期范围查询老师占用'
    UNION ALL SELECT @duty_menu_id, 'campus:duty:list', '查询值班列表',
           'GET /yq-admin/api/duties', 2221, '分页筛选班级与校区值班'
    UNION ALL SELECT @duty_menu_id, 'campus:duty:detail', '查询值班详情',
           'GET /yq-admin/api/duties/{id}', 2222, '查询单条值班记录'
    UNION ALL SELECT @duty_menu_id, 'campus:duty:create', '新增值班',
           'POST /yq-admin/api/duties', 2223, '新增班级或校区统一值班'
    UNION ALL SELECT @duty_menu_id, 'campus:duty:update', '修改值班',
           'PUT /yq-admin/api/duties/{id}', 2224, '修改值班并校验时间冲突'
    UNION ALL SELECT @duty_menu_id, 'campus:duty:delete', '删除值班',
           'DELETE /yq-admin/api/duties/{id}', 2225, '删除一条值班记录'
    UNION ALL SELECT @duty_menu_id, 'campus:duty:daily', '查询日期值班面板',
           'GET /yq-admin/api/duties/daily', 2226, '根据当天实际课表生成排班槽位'
    UNION ALL SELECT @duty_menu_id, 'campus:duty:daily-save', '覆盖保存日期值班',
           'PUT /yq-admin/api/duties/daily', 2227, '事务覆盖保存当天最终排班结果'
) seed
WHERE seed.parent_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_permission p WHERE p.permission_code = seed.permission_code);

-- 超级管理员显式拥有新权限，角色管理页面能够完整回显。
INSERT IGNORE INTO sys_role_permission (role_id, permission_id, created_at)
SELECT role.id, permission.id, NOW()
FROM sys_role role
JOIN sys_permission permission ON permission.permission_code IN (
    'campus:schedule:detail', 'campus:schedule:temporary',
    'campus:teacher-schedule:list', 'campus:duty:list', 'campus:duty:detail',
    'campus:duty:create', 'campus:duty:update', 'campus:duty:delete',
    'campus:duty:daily', 'campus:duty:daily-save'
)
WHERE role.role_code = 'SUPER_ADMIN';

COMMIT;
