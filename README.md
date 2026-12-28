# GNSS 智能跑步训练分析平台

> 毕业设计：**《GNSS 的智能跑步训练分析平台的设计与实现》**
> 作者：陈凯壮（中北大学 软件学院）｜指导教师：谷佳文

在开源脚手架上二次开发而成的跑步训练数据平台：手机 / 手表采集 GNSS 轨迹与心率，平台完成轨迹清洗、配速分段着色、心率区间分析、训练负荷评估、周期化训练计划跟踪与跑友社交。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 17 · Spring Boot · Spring Security · MyBatis-Plus · MySQL 8 · Redis |
| 前端 | Vue 3 · TypeScript · Element Plus · ECharts · Sass · Vite |
| 地图 | 百度地图 JS API（GL 版）· 百度 Web 服务 API |
| 数据接入 | Apple Health 导出包 / Health Auto Export Webhook / GPX · FIT · TCX |

## 目录结构

```
gnss-run/
├── backend/          # Spring Boot 后端（基于 youlai-boot 二次开发）
├── frontend/         # Vue3 + TS 前端（基于 vue3-element-admin 二次开发）
├── docs/             # 设计文档、数据模型、接口说明
└── README.md
```

## 快速开始

```bash
# 1. 数据库与缓存
docker run -d --name run-mysql -p 127.0.0.1:3307:3306 \
  -e MYSQL_ROOT_PASSWORD=<your-password> -e MYSQL_DATABASE=youlai_admin mysql:8
docker exec -i run-mysql mysql -uroot -p<your-password> < backend/sql/youlai-admin.sql
docker run -d --name run-redis -p 127.0.0.1:6380:6379 redis:7-alpine redis-server --requirepass <redis-password>

# 2. 本地配置（含口令，已被 .gitignore 忽略）
cp backend/src/main/resources/application-local.yml.example backend/src/main/resources/application-local.yml
# 填入真实口令后启动

# 3. 后端
cd backend && mvn -DskipTests package
java -jar target/youlai-boot.jar --spring.profiles.active=local

# 4. 前端
cd frontend && pnpm install && pnpm dev
```

## 功能清单（对应任务书六项）

1. **跑步轨迹记录** — 接入定位，实时记录路线与配速
2. **配速分段分析** — 按公里分段，地图上以颜色区分快慢
3. **训练计划管理** — 周期化计划，自动跟踪完成情况
4. **心率区间分析** — 心率数据接入，轨迹上标注区间分布
5. **跑友社交互动** — 路线分享、约跑活动、排行榜
6. **训练效果评估** — 综合配速 / 心率 / 距离的进步趋势评估

详见 `docs/设计说明.md`。

## 致谢与许可

本项目基于以下开源项目二次开发，保留其原始许可证：

- 后端脚手架 [youlai-boot](https://github.com/youlaitech/youlai-boot) — Apache-2.0
- 前端脚手架 [vue3-element-admin](https://github.com/youlaitech/vue3-element-admin) — MIT

本项目新增代码以 MIT 许可发布。
