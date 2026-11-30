-- 校区管理菜单权限初始化脚本。
--
-- 脚本可重复执行：权限编码唯一，重复执行时只会校正名称、层级、排序和状态。

START TRANSACTION;

-- 一级目录：与“系统管理”平级。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(0, 'campus', '校区管理', 'MENU', NULL, 20, '维护线下授课地点和负责人', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    sort_num = VALUES(sort_num),
    description = VALUES(description),
    status = VALUES(status);

SELECT id INTO @campus_menu_id
FROM sys_permission
WHERE permission_code = 'campus';

-- 二级目录：全部直接挂在校区管理根权限下。
INSERT INTO sys_permission
(parent_id, permission_code, permission_name, permission_type, api_path, sort_num, description, status)
VALUES
(@campus_menu_id, 'campus:campus', '校区管理', 'MENU', NULL, 2000, '维护校区基础资料、线下授课地点和负责人', 'ACTIVE'),
(@campus_menu_id, 'campus:course', '课程管理', 'MENU', NULL, 2010, '维护课程主表和课程详情', 'ACTIVE'),
(@campus_menu_id, 'campus:class', '班级管理', 'MENU', NULL, 2020, '维护班级、班主任、校区、课程关系', 'ACTIVE'),
(@campus_menu_id, 'campus:schedule', '课表管理', 'MENU', NULL, 2030, '生成班级课表、查看日历、分配老师、临时加课', 'ACTIVE'),
(@campus_menu_id, 'campus:teacher-schedule', '老师课表', 'MENU', NULL, 2040, '按时间范围查看老师上课占用情况', 'ACTIVE'),
(@campus_menu_id, 'campus:duty', '值班管理', 'MENU', NULL, 2050, '按日期安排班级值班和校区统一值班', 'ACTIVE'),
(@campus_menu_id, 'campus:homework', '作业管理', 'MENU', NULL, 2060, '涉及文件上传与下载，计划在 Day4 实现', 'ACTIVE')
ON DUPLICATE KEY UPDATE
    parent_id = VALUES(parent_id),
    permission_name = VALUES(permission_name),
    permission_type = VALUES(permission_type),
    api_path = VALUES(api_path),
    sort_num = VALUES(sort_num),
    description = VALUES(description),
    status = VALUES(status);

COMMIT;
