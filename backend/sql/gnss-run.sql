-- =============================================================
-- GNSS 智能跑步训练分析平台 —— 业务表（MySQL 8）
-- 依赖 youlai-admin.sql（系统表），此处仅新增业务表
-- =============================================================
USE youlai_admin;
SET NAMES utf8mb4;

-- -------------------------------------------------------------
-- 1. 跑步记录（一次运动 = 一条记录）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `run_record`;
CREATE TABLE `run_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `source` varchar(20) NOT NULL COMMENT '数据来源: APPLE_EXPORT/APPLE_HAE/GPX/FIT/MANUAL',
  `source_uuid` varchar(100) NOT NULL COMMENT '外部唯一标识（幂等去重）',
  `sport_type` varchar(20) NOT NULL DEFAULT 'RUN' COMMENT '运动类型: RUN/RIDE/WALK',
  `title` varchar(100) DEFAULT NULL COMMENT '标题',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `duration_s` int NOT NULL DEFAULT '0' COMMENT '时长(秒)',
  `distance_m` int NOT NULL DEFAULT '0' COMMENT '距离(米)',
  `avg_hr` smallint DEFAULT NULL COMMENT '平均心率',
  `max_hr` smallint DEFAULT NULL COMMENT '最大心率',
  `calories` int DEFAULT NULL COMMENT '消耗(千卡)',
  `elevation_gain` int DEFAULT NULL COMMENT '累计爬升(米)',
  `has_gps` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否有GPS轨迹: 0无(跑步机) 1有',
  `raw_file_id` bigint DEFAULT NULL COMMENT '原始文件ID',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_by` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除: 0否 1是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_source_uuid` (`user_id`,`source`,`source_uuid`) USING BTREE,
  KEY `idx_user_start` (`user_id`,`start_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='跑步记录';

-- -------------------------------------------------------------
-- 2. 轨迹 / 心率采样点
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `run_point`;
CREATE TABLE `run_point` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `record_id` bigint NOT NULL COMMENT '跑步记录ID',
  `seq` int NOT NULL COMMENT '序号（从0开始）',
  `ts` datetime DEFAULT NULL COMMENT '采样时间',
  `lat` decimal(10,7) DEFAULT NULL COMMENT '纬度',
  `lng` decimal(10,7) DEFAULT NULL COMMENT '经度',
  `ele` decimal(7,2) DEFAULT NULL COMMENT '海拔(米)',
  `hr` smallint DEFAULT NULL COMMENT '心率',
  `speed` decimal(6,3) DEFAULT NULL COMMENT '速度(m/s)',
  `cadence` smallint DEFAULT NULL COMMENT '步频(步/分)',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_record_seq` (`record_id`,`seq`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='轨迹与心率采样点';

-- -------------------------------------------------------------
-- 3. 公里分段（配速 / 心率区间）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `run_split`;
CREATE TABLE `run_split` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `record_id` bigint NOT NULL COMMENT '跑步记录ID',
  `km_index` int NOT NULL COMMENT '第几公里（从1开始）',
  `distance_m` int NOT NULL DEFAULT '0' COMMENT '本段距离(米)',
  `duration_s` int NOT NULL DEFAULT '0' COMMENT '本段用时(秒)',
  `pace_s_per_km` int DEFAULT NULL COMMENT '配速(秒/公里)',
  `avg_hr` smallint DEFAULT NULL COMMENT '本段平均心率',
  `max_hr` smallint DEFAULT NULL COMMENT '本段最大心率',
  `hr_zone` tinyint DEFAULT NULL COMMENT '心率区间 1-5',
  `elevation_gain` int DEFAULT NULL COMMENT '本段爬升(米)',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_record_km` (`record_id`,`km_index`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公里分段分析';

-- -------------------------------------------------------------
-- 4. 导入任务（Apple Health / GPX / FIT）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `run_import_job`;
CREATE TABLE `run_import_job` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `source` varchar(20) NOT NULL COMMENT '来源: APPLE_EXPORT/APPLE_HAE/GPX/FIT',
  `file_name` varchar(255) DEFAULT NULL COMMENT '文件名',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小(字节)',
  `status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING/PARSING/SUCCESS/FAILED',
  `total_count` int DEFAULT '0' COMMENT '解析出的运动条数',
  `success_count` int DEFAULT '0' COMMENT '成功入库条数',
  `skip_count` int DEFAULT '0' COMMENT '重复跳过条数',
  `error_msg` varchar(1000) DEFAULT NULL COMMENT '错误信息',
  `create_by` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_time` (`user_id`,`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='运动数据导入任务';

-- -------------------------------------------------------------
-- 5. 训练计划（周期化）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `train_plan`;
CREATE TABLE `train_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `name` varchar(100) NOT NULL COMMENT '计划名称',
  `goal_type` varchar(20) NOT NULL DEFAULT '10K' COMMENT '目标: 5K/10K/HM/FM',
  `start_date` date NOT NULL COMMENT '开始日期',
  `end_date` date NOT NULL COMMENT '结束日期',
  `weeks` tinyint NOT NULL DEFAULT '4' COMMENT '周期(周)',
  `total_distance_km` decimal(6,1) DEFAULT NULL COMMENT '计划总里程(公里)',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态: 0草稿 1进行中 2已完成 3已中止',
  `description` varchar(500) DEFAULT NULL COMMENT '说明',
  `create_by` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_status` (`user_id`,`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='训练计划';

-- -------------------------------------------------------------
-- 6. 训练计划条目（每天一项）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `train_plan_item`;
CREATE TABLE `train_plan_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plan_id` bigint NOT NULL COMMENT '计划ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `week_index` tinyint NOT NULL COMMENT '第几周',
  `day_of_week` tinyint NOT NULL COMMENT '周几 1-7',
  `plan_date` date NOT NULL COMMENT '计划日期',
  `item_type` varchar(20) NOT NULL DEFAULT 'EASY' COMMENT '类型: EASY/TEMPO/INTERVAL/LSD/REST/STRENGTH',
  `target_distance_m` int DEFAULT NULL COMMENT '目标距离(米)',
  `target_duration_s` int DEFAULT NULL COMMENT '目标时长(秒)',
  `target_pace_min` int DEFAULT NULL COMMENT '目标配速下限(秒/公里)',
  `target_pace_max` int DEFAULT NULL COMMENT '目标配速上限(秒/公里)',
  `note` varchar(255) DEFAULT NULL COMMENT '备注',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态: 0待完成 1已完成 2已跳过',
  `matched_record_id` bigint DEFAULT NULL COMMENT '匹配的跑步记录ID',
  `match_score` tinyint DEFAULT NULL COMMENT '匹配得分 0-100',
  `create_by` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_plan_date` (`plan_id`,`plan_date`) USING BTREE,
  KEY `idx_user_date` (`user_id`,`plan_date`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='训练计划条目';

-- -------------------------------------------------------------
-- 7. 跑者画像（心率区间 / 体重 / 周目标）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `run_user_profile`;
CREATE TABLE `run_user_profile` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `gender` tinyint DEFAULT NULL COMMENT '性别: 1男 2女',
  `birth_date` date DEFAULT NULL COMMENT '出生日期',
  `height_cm` smallint DEFAULT NULL COMMENT '身高(厘米)',
  `weight_kg` decimal(5,1) DEFAULT NULL COMMENT '体重(公斤)',
  `max_hr` smallint DEFAULT NULL COMMENT '最大心率（空则按 220-年龄 估算）',
  `resting_hr` smallint DEFAULT NULL COMMENT '静息心率',
  `weekly_goal_km` decimal(5,1) DEFAULT NULL COMMENT '周跑量目标(公里)',
  `create_by` bigint DEFAULT NULL COMMENT '创建人',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='跑者画像';

-- ============ 跑步训练模块菜单 ============
INSERT INTO sys_menu (parent_id, tree_path, name, type, route_name, route_path, component, perm, keep_alive, visible, sort, icon, redirect, create_time, update_time)
SELECT 0, '0', '跑步训练', 'C', NULL, '/run', 'Layout', NULL, NULL, 1, 2, 'el-icon-Promotion', '/run/record', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM (SELECT id FROM sys_menu WHERE route_path = '/run' AND parent_id = 0) t);

INSERT INTO sys_menu (parent_id, tree_path, name, type, route_name, route_path, component, perm, keep_alive, visible, sort, icon, redirect, create_time, update_time)
SELECT p.id, CONCAT('0,', p.id), '跑步记录', 'M', 'RunRecord', 'record', 'run/record/index', NULL, 1, 1, 1, 'el-icon-List', NULL, NOW(), NOW()
FROM sys_menu p
WHERE p.route_path = '/run' AND p.parent_id = 0
  AND NOT EXISTS (SELECT 1 FROM (SELECT id FROM sys_menu WHERE component = 'run/record/index') t);

-- 超级管理员 / 系统管理员 授权
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id FROM sys_role r CROSS JOIN sys_menu m
WHERE r.code IN ('ROOT', 'ADMIN') AND m.component = 'run/record/index' OR (r.code IN ('ROOT','ADMIN') AND m.route_path = '/run' AND m.parent_id = 0 AND m.type = 'C');
