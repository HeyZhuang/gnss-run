-- 裁剪若依底座冗余菜单（代码生成 / 演示组件 / 多级菜单 / 路由示例 / 数据大屏）
DELETE FROM sys_role_menu WHERE menu_id IN (
  2,3,4,5,6,
  401,402,403,404,40101,40102,40104,40201,40202,40203,40204,40205,40401,40402,
  501,50101,5010101,5010102,601,602,603,604,605
);
DELETE FROM sys_menu WHERE id IN (
  2,3,4,5,6,
  401,402,403,404,40101,40102,40104,40201,40202,40203,40204,40205,40401,40402,
  501,50101,5010101,5010102,601,602,603,604,605
);

-- 新增跑步模块菜单
INSERT INTO sys_menu (id, parent_id, tree_path, name, type, route_name, route_path, component, perm, keep_alive, visible, sort, icon)
VALUES
 (5010105, 5010103, '0,5010103', '跑者画像', 'M', 'RunProfile', 'profile', 'run/profile/index', NULL, 1, 1, 2, 'el-icon-User'),
 (5010106, 5010103, '0,5010103', '训练负荷', 'M', 'RunLoad', 'load', 'run/load/index', NULL, 1, 1, 3, 'el-icon-DataLine'),
 (5010107, 5010103, '0,5010103', '训练计划', 'M', 'RunPlan', 'plan', 'run/plan/index', NULL, 1, 1, 4, 'el-icon-Calendar'),
 (5010108, 5010103, '0,5010103', '跑友圈', 'M', 'RunSocial', 'social', 'run/social/index', NULL, 1, 1, 5, 'el-icon-ChatDotRound')
ON DUPLICATE KEY UPDATE name = VALUES(name), component = VALUES(component), sort = VALUES(sort);

-- 代码生成表已无用途
DROP TABLE IF EXISTS gen_table_column;
DROP TABLE IF EXISTS gen_table;

-- -------------------------------------------------------------
-- 新增业务菜单（跑者画像 / 训练负荷 / 训练计划 / 跑友圈）角色授权
-- 角色 1=超级管理员，2=普通管理员
-- -------------------------------------------------------------
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT r.id, m.id FROM `sys_role` r, `sys_menu` m
WHERE r.id IN (1, 2) AND m.id IN (5010105, 5010106, 5010107, 5010108)
  AND NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.role_id = r.id AND rm.menu_id = m.id);
