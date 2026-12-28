<template>
  <div
    v-loading="loading"
    class="run-detail"
    element-loading-background="rgba(7, 9, 12, 0.78)"
  >
    <div class="rd-wrap">
      <!-- 顶部：返回 + 品牌 -->
      <div class="rd-top">
        <button class="rd-back" type="button" @click="goBack">
          <span class="rd-back__ar">←</span> 跑步记录
        </button>
        <div class="rd-brand">数字藏经阁<i>·</i>跑步训练分析</div>
      </div>

      <!-- 标题区 -->
      <div class="rd-head">
        <h1 class="rd-title">{{ record?.title || "跑步记录" }}</h1>
        <div class="rd-meta">
          <span>{{ record?.startTime || "-" }}</span>
          <i class="dot-sep"></i>
          <span>{{ km }} km</span>
          <i class="dot-sep"></i>
          <span>均配速 {{ fmtPace(record?.avgPace ?? null) }}</span>
        </div>
      </div>

      <div class="rd-grid">
        <!-- 轨迹 -->
        <section class="panel panel-map">
          <div class="panel-hd">
            <h2>轨迹与配速色带</h2>
            <span class="hd-note">BD-09 · 按公里分段</span>
          </div>
          <div id="run-map" class="map"></div>
          <div class="legend">
            <span v-for="(c, i) in PACE_COLORS" :key="i" class="legend-item">
              <i :style="{ background: c }"></i>{{ PACE_LABELS[i] }}
            </span>
            <span class="legend-tip">越绿越快</span>
          </div>
        </section>

        <div class="rd-side">
          <!-- 关键指标 -->
          <section class="panel">
            <div class="panel-hd">
              <h2>关键指标</h2>
              <span class="hd-note">本次跑步</span>
            </div>
            <div class="kpi-grid">
              <div class="kpi">
                <div class="v">{{ km }}<small>km</small></div>
                <div class="l">距离</div>
              </div>
              <div class="kpi">
                <div class="v">{{ fmtDuration(record?.durationS ?? 0) }}</div>
                <div class="l">用时</div>
              </div>
              <div class="kpi">
                <div class="v">{{ fmtPace(record?.avgPace ?? null) }}</div>
                <div class="l">平均配速</div>
              </div>
              <div class="kpi">
                <div class="v">{{ record?.avgHr ?? "-" }}<small>bpm</small></div>
                <div class="l">平均心率</div>
              </div>
              <div class="kpi">
                <div class="v">{{ record?.maxHr ?? "-" }}<small>bpm</small></div>
                <div class="l">最大心率</div>
              </div>
              <div class="kpi">
                <div class="v">{{ record?.elevationGain ?? 0 }}<small>m</small></div>
                <div class="l">累计爬升</div>
              </div>
            </div>
          </section>

          <!-- 心率区间 -->
          <section class="panel">
            <div class="panel-hd">
              <h2>心率区间分布</h2>
              <span class="hd-note">Karvonen 储备心率法</span>
            </div>
            <ECharts :options="zoneOption" height="205px" />
            <div class="zone-tip">
              最大心率 {{ detail?.maxHrSetting }} / 静息心率 {{ detail?.restingHrSetting }}，来自跑者画像
            </div>
          </section>
        </div>
      </div>

      <!-- 分段 -->
      <section class="panel panel-split">
        <div class="panel-hd">
          <h2>分段配速与心率</h2>
          <span class="hd-note">共 {{ splits.length }} 段</span>
        </div>
        <ECharts :options="splitOption" :height="isMobile ? '200px' : '200px'" />

        <!-- 桌面：自绘表格 -->
        <div v-if="!isMobile" class="split-table">
          <div class="st-row st-head">
            <span>公里</span>
            <span class="num">本段距离</span>
            <span class="num">用时</span>
            <span class="num">配速</span>
            <span>配速评价</span>
            <span class="num">平均心率</span>
            <span class="num">最大心率</span>
            <span>心率区间</span>
            <span class="num">爬升</span>
          </div>
          <div v-for="row in splits" :key="row.kmIndex" class="st-row">
            <span class="st-km">{{ row.kmIndex }}</span>
            <span class="num">{{ row.distanceM }} m</span>
            <span class="num">{{ fmtDuration(row.durationS) }}</span>
            <span class="num st-pace">{{ fmtPace(row.paceSPerKm) }}</span>
            <span class="st-level">
              <i class="dot" :style="{ background: PACE_COLORS[(row.paceLevel ?? 3) - 1] }"></i>
              {{ PACE_LABELS[(row.paceLevel ?? 3) - 1] }}
            </span>
            <span class="num">{{ row.avgHr ?? "-" }}</span>
            <span class="num">{{ row.maxHr ?? "-" }}</span>
            <span>
              <em
                v-if="row.hrZone"
                class="zone-chip"
                :style="{ color: ZONE_COLORS[(row.hrZone ?? 1) - 1], borderColor: ZONE_COLORS[(row.hrZone ?? 1) - 1] }"
              >
                Z{{ row.hrZone }}
              </em>
              <template v-else>-</template>
            </span>
            <span class="num">{{ row.elevationGain ?? 0 }} m</span>
          </div>
          <div v-if="!splits.length" class="empty">暂无分段数据</div>
        </div>

        <!-- 移动端：分段卡片 -->
        <div v-else class="split-cards">
          <div v-for="row in splits" :key="row.kmIndex" class="split-card">
            <div class="sc-head">
              <span class="sc-km">第 {{ row.kmIndex }} 公里</span>
              <span class="sc-pace">{{ fmtPace(row.paceSPerKm) }}</span>
              <span class="sc-level">
                <i class="dot" :style="{ background: PACE_COLORS[(row.paceLevel ?? 3) - 1] }"></i>
                {{ PACE_LABELS[(row.paceLevel ?? 3) - 1] }}
              </span>
              <em
                v-if="row.hrZone"
                class="zone-chip sc-zone"
                :style="{ color: ZONE_COLORS[(row.hrZone ?? 1) - 1], borderColor: ZONE_COLORS[(row.hrZone ?? 1) - 1] }"
              >
                Z{{ row.hrZone }}
              </em>
            </div>
            <div class="sc-meta">
              <span>{{ row.distanceM }} m</span>
              <span>用时 {{ fmtDuration(row.durationS) }}</span>
              <span>心率 {{ row.avgHr ?? "-" }}/{{ row.maxHr ?? "-" }}</span>
              <span>爬升 {{ row.elevationGain ?? 0 }} m</span>
            </div>
          </div>
          <div v-if="!splits.length" class="empty">暂无分段数据</div>
        </div>
      </section>

      <div class="rd-foot">数据来源：GNSS 轨迹 + 心率带 / Apple Watch 导入</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onActivated, onBeforeUnmount, onDeactivated, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import ECharts from "@/components/ECharts/index.vue";
import RunAPI from "@/api/run";
import type { RunRecordDetail, RunSplitItem } from "@/api/run/types";
import { haversine, loadBaiduMap } from "@/utils/baidu-map";

/** 配速分级色（与开题口径一致：很快→很慢 = 绿—黄—橙—红—深红） */
const PACE_COLORS = ["#16a34a", "#84cc16", "#f59e0b", "#f97316", "#dc2626"];
const PACE_LABELS = ["很快", "快", "中等", "慢", "很慢"];
const ZONE_NAMES = ["热身", "燃脂", "有氧", "阈值", "无氧"];
const ZONE_COLORS = ["#94a3b8", "#38bdf8", "#22c55e", "#f59e0b", "#ef4444"];

/** 黑金主题图表基础样式 */
const GOLD = "#d4af37";
const AXIS_LINE = "rgba(212, 175, 55, 0.22)";
const SPLIT_LINE = "rgba(255, 255, 255, 0.06)";
const AXIS_TEXT = "#8b93a3";
const TOOLTIP = {
  backgroundColor: "rgba(10, 13, 18, 0.94)",
  borderColor: "rgba(212, 175, 55, 0.35)",
  borderWidth: 1,
  padding: [8, 12],
  textStyle: { color: "#e6e8ec", fontSize: 12 },
};

const route = useRoute();
const router = useRouter();
const loading = ref(true);
const detail = ref<RunRecordDetail | null>(null);
const record = computed(() => detail.value?.record ?? null);
const splits = computed<RunSplitItem[]>(() => detail.value?.splits ?? []);
const km = computed(() => ((record.value?.distanceM ?? 0) / 1000).toFixed(2));

let map: any = null;

/** 移动端（<768px）用卡片列表代替 9 列宽表 */
const isMobile = ref(false);
let mq: MediaQueryList | null = null;
const onMediaChange = (e: MediaQueryListEvent) => {
  isMobile.value = e.matches;
};

function fmtDuration(sec: number) {
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = sec % 60;
  const pad = (n: number) => String(n).padStart(2, "0");
  return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${m}:${pad(s)}`;
}

function fmtPace(sec: number | null) {
  if (!sec) {
    return "-";
  }
  return `${Math.floor(sec / 60)}'${String(sec % 60).padStart(2, "0")}"`;
}

function goBack() {
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push("/run/record");
  }
}

/** 心率区间分布柱状图（黑金） */
const zoneOption = computed(() => {
  const zs = detail.value?.zoneSeconds ?? {};
  const data = [1, 2, 3, 4, 5].map((z) => Math.round((Number(zs[z]) || 0) / 60));
  const total = data.reduce((a, b) => a + b, 0) || 1;
  return {
    grid: { left: 40, right: 16, top: 26, bottom: 26 },
    tooltip: {
      ...TOOLTIP,
      trigger: "axis",
      axisPointer: { type: "shadow", shadowStyle: { color: "rgba(212, 175, 55, 0.08)" } },
      formatter: (p: any) => `${p[0].name}：${p[0].value} 分钟（${((p[0].value / total) * 100).toFixed(0)}%）`,
    },
    xAxis: {
      type: "category",
      data: ZONE_NAMES.map((n, i) => `Z${i + 1} ${n}`),
      axisLine: { lineStyle: { color: AXIS_LINE } },
      axisTick: { show: false },
      axisLabel: { fontSize: 11, color: AXIS_TEXT },
    },
    yAxis: {
      type: "value",
      name: "分钟",
      nameTextStyle: { color: AXIS_TEXT, fontSize: 10 },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { fontSize: 11, color: AXIS_TEXT },
      splitLine: { lineStyle: { color: SPLIT_LINE } },
    },
    series: [
      {
        type: "bar",
        barWidth: "46%",
        data: data.map((v, i) => ({
          value: v,
          itemStyle: { color: ZONE_COLORS[i], borderRadius: [2, 2, 0, 0] },
        })),
        label: { show: true, position: "top", fontSize: 11, color: "#c8cdd8" },
      },
    ],
  };
});

/** 分段配速 + 心率双轴折线（黑金） */
const splitOption = computed(() => {
  const s = splits.value;
  const m = isMobile.value;
  return {
    grid: m ? { left: 34, right: 34, top: 30, bottom: 18 } : { left: 48, right: 48, top: 34, bottom: 22 },
    tooltip: { ...TOOLTIP, trigger: "axis", confine: true },
    legend: {
      data: ["配速", "平均心率"],
      top: 0,
      itemWidth: m ? 14 : 22,
      itemHeight: m ? 3 : 3,
      icon: "roundRect",
      textStyle: { fontSize: m ? 10 : 11, color: "#9aa3b2" },
    },
    xAxis: {
      type: "category",
      data: s.map((i) => `${i.kmIndex}km`),
      axisLine: { lineStyle: { color: AXIS_LINE } },
      axisTick: { show: false },
      axisLabel: { fontSize: m ? 10 : 11, color: AXIS_TEXT, interval: s.length > 8 ? "auto" : 0 },
    },
    yAxis: [
      {
        type: "value",
        name: m ? "" : "秒/km",
        nameTextStyle: { color: AXIS_TEXT, fontSize: 10 },
        inverse: true,
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { fontSize: m ? 10 : 11, color: AXIS_TEXT },
        splitLine: { lineStyle: { color: SPLIT_LINE } },
      },
      {
        type: "value",
        name: m ? "" : "bpm",
        nameTextStyle: { color: AXIS_TEXT, fontSize: 10 },
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { fontSize: m ? 10 : 11, color: AXIS_TEXT },
        splitLine: { show: false },
      },
    ],
    series: [
      {
        name: "配速",
        type: "line",
        smooth: true,
        symbolSize: 5,
        data: s.map((i) => i.paceSPerKm),
        itemStyle: { color: "#e8c86a" },
        lineStyle: { width: 2, color: "#e8c86a" },
      },
      {
        name: "平均心率",
        type: "line",
        yAxisIndex: 1,
        smooth: true,
        symbolSize: 5,
        data: s.map((i) => i.avgHr),
        itemStyle: { color: "#e2604f" },
        lineStyle: { width: 2, color: "#e2604f" },
      },
    ],
  };
});

async function initMap() {
  const d = detail.value;
  if (!d || !d.points.length) {
    return;
  }
  await loadBaiduMap();
  const BMapGL = (window as any).BMapGL;
  map = new BMapGL.Map("run-map");
  const pts = d.points;

  // 按公里分段聚合点列（与后端一致的里程积分规则）
  const buckets: any[][] = [[]];
  let cum = 0;
  let last = pts[0];
  buckets[0].push(new BMapGL.Point(last.lng, last.lat));
  for (let i = 1; i < pts.length; i++) {
    const p = pts[i];
    let dist = haversine(last.lat, last.lng, p.lat, p.lng);
    if (dist < 0.3) {
      dist = 0;
    }
    cum += dist;
    const idx = Math.floor(cum / 1000);
    while (buckets.length <= idx) {
      buckets.push([]);
    }
    if (buckets[idx].length === 0 && idx > 0 && buckets[idx - 1].length) {
      buckets[idx].push(buckets[idx - 1][buckets[idx - 1].length - 1]);
    }
    buckets[idx].push(new BMapGL.Point(p.lng, p.lat));
    last = p;
  }

  const allPoints: any[] = [];
  buckets.forEach((path, i) => {
    if (path.length < 2) {
      return;
    }
    const level = d.splits[i]?.paceLevel ?? 3;
    map.addOverlay(
      new BMapGL.Polyline(path, {
        strokeColor: PACE_COLORS[level - 1],
        strokeWeight: 6,
        strokeOpacity: 0.95,
      })
    );
    allPoints.push(...path);
    if (i > 0) {
      map.addOverlay(
        new BMapGL.Marker(path[0], {
          width: 8,
          height: 8,
          label: new BMapGL.Label(`${i}km`, { offset: new BMapGL.Size(8, -8) }),
        })
      );
    }
  });

  map.setViewport(allPoints);
  map.enableScrollWheelZoom(true);
}

/** 本页为沉浸式黑金页：隐藏后台侧栏 / 面包屑 / 标签栏 */
function enterImmersive() {
  document.body.classList.add("run-immersive");
}
function leaveImmersive() {
  document.body.classList.remove("run-immersive");
}

onMounted(async () => {
  enterImmersive();
  mq = window.matchMedia("(max-width: 767px)");
  isMobile.value = mq.matches;
  mq.addEventListener("change", onMediaChange);
  try {
    const id = String(route.params.id);
    detail.value = await RunAPI.getDetail(id);
    await nextTick();
    await initMap();
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : "加载失败");
  } finally {
    loading.value = false;
  }
});

onActivated(enterImmersive);
onDeactivated(leaveImmersive);

onBeforeUnmount(() => {
  leaveImmersive();
  map = null;
  mq?.removeEventListener("change", onMediaChange);
});
</script>

<style scoped>
/* ============ 主题变量（对齐数字藏经阁黑金） ============ */
.run-detail {
  --gold: #d4af37;
  --gold-soft: #f0d97a;
  --gold-dim: rgba(212, 175, 55, 0.55);
  --ink: #07090c;
  --panel-bg: #0b0e13;
  --line: rgba(212, 175, 55, 0.16);
  --hair: rgba(255, 255, 255, 0.05);
  --txt: #e6e8ec;
  --txt-dim: #8b93a3;
  --serif: "Noto Serif SC", "Songti SC", "SimSun", "STSong", serif;

  position: relative;
  min-height: 100%;
  height: auto;
  padding: 0;
  background:
    radial-gradient(900px 420px at 78% -8%, rgba(212, 175, 55, 0.09), transparent 70%),
    radial-gradient(700px 380px at 6% 0%, rgba(60, 90, 150, 0.1), transparent 70%),
    var(--ink);
  color: var(--txt);
}

.rd-wrap {
  max-width: 1240px;
  margin: 0 auto;
  padding: 18px 22px 34px;
}

/* ============ 顶部 ============ */
.rd-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(212, 175, 55, 0.14);
}

.rd-back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0;
  font-size: 13px;
  color: var(--gold-dim);
  background: none;
  border: none;
  cursor: pointer;
  transition: color 0.2s;
}

.rd-back:hover {
  color: var(--gold-soft);
}

.rd-back__ar {
  font-size: 14px;
  line-height: 1;
}

.rd-brand {
  font-size: 11px;
  letter-spacing: 2px;
  color: rgba(212, 175, 55, 0.62);
  white-space: nowrap;
}

.rd-brand i {
  margin: 0 6px;
  font-style: normal;
  color: rgba(212, 175, 55, 0.35);
}

.rd-head {
  padding: 18px 0 16px;
}

.rd-title {
  margin: 0;
  font-family: var(--serif);
  font-size: 26px;
  font-weight: 600;
  letter-spacing: 1px;
  color: #f4efe2;
}

.rd-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
  font-size: 12.5px;
  color: var(--txt-dim);
  font-variant-numeric: tabular-nums;
}

.dot-sep {
  width: 3px;
  height: 3px;
  background: rgba(212, 175, 55, 0.5);
  border-radius: 50%;
}

/* ============ 栅格 ============ */
.rd-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr);
  gap: 14px;
  align-items: start;
}

.rd-side {
  display: grid;
  gap: 14px;
  min-width: 0;
}

.panel-split {
  margin-top: 14px;
}

/* ============ 面板 ============ */
.panel {
  position: relative;
  padding: 14px 16px 16px;
  background:
    linear-gradient(168deg, rgba(255, 255, 255, 0.035), rgba(255, 255, 255, 0) 58%),
    var(--panel-bg);
  border: 1px solid var(--line);
  border-radius: 2px;
  min-width: 0;
}

.panel::before {
  content: "";
  position: absolute;
  top: -1px;
  left: -1px;
  width: 64px;
  height: 1px;
  background: linear-gradient(90deg, var(--gold), rgba(212, 175, 55, 0));
}

.panel-hd {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 10px;
  padding-bottom: 9px;
  border-bottom: 1px solid var(--hair);
}

.panel-hd h2 {
  position: relative;
  margin: 0;
  padding-left: 10px;
  font-family: var(--serif);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.6px;
  color: #f2ead6;
}

.panel-hd h2::before {
  content: "";
  position: absolute;
  top: 3px;
  bottom: 2px;
  left: 0;
  width: 2px;
  background: var(--gold);
}

.hd-note {
  font-size: 11px;
  letter-spacing: 0.6px;
  color: rgba(212, 175, 55, 0.68);
  white-space: nowrap;
}

/* ============ 地图 ============ */
.map {
  width: 100%;
  height: 470px;
  overflow: hidden;
  background: #0d1117;
  border: 1px solid rgba(255, 255, 255, 0.06);
  /* 底图轻微压暗，融入黑金页；不改变轨迹语义色 */
  filter: saturate(0.9) brightness(0.94);
}

.legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 14px;
  margin-top: 11px;
  font-size: 11.5px;
  color: var(--txt-dim);
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.legend-item i {
  display: inline-block;
  width: 16px;
  height: 4px;
  border-radius: 1px;
}

.legend-tip {
  margin-left: auto;
  color: rgba(212, 175, 55, 0.6);
  letter-spacing: 0.5px;
}

/* ============ KPI ============ */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
}

.kpi {
  padding: 9px 10px;
  border-left: 1px solid rgba(212, 175, 55, 0.1);
}

.kpi:nth-child(3n + 1) {
  padding-left: 0;
  border-left: none;
}

.kpi:nth-child(n + 4) {
  border-top: 1px solid rgba(212, 175, 55, 0.1);
}

.kpi .v {
  font-family: var(--serif);
  font-size: 23px;
  font-weight: 600;
  line-height: 1.15;
  color: var(--gold-soft);
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.kpi .v small {
  margin-left: 3px;
  font-family: inherit;
  font-size: 11px;
  font-weight: 400;
  color: rgba(212, 175, 55, 0.55);
}

.kpi .l {
  margin-top: 3px;
  font-size: 11px;
  letter-spacing: 1.2px;
  color: #808a9b;
}

.zone-tip {
  margin-top: 6px;
  font-size: 11px;
  text-align: right;
  color: rgba(139, 147, 163, 0.7);
}

/* ============ 分段表格（自绘） ============ */
.split-table {
  margin-top: 12px;
  font-size: 12.5px;
}

.st-row {
  display: grid;
  grid-template-columns: 58px 1.05fr 0.9fr 0.9fr 1.1fr 0.95fr 0.95fr 0.85fr 0.8fr;
  align-items: center;
  gap: 4px;
  padding: 8px 4px;
  border-bottom: 1px solid var(--hair);
  color: #cfd4de;
  transition: background 0.18s;
}

.st-row:last-child {
  border-bottom: none;
}

.st-row.st-head {
  padding-bottom: 9px;
  font-size: 11px;
  letter-spacing: 0.8px;
  color: rgba(212, 175, 55, 0.7);
  border-bottom: 1px solid rgba(212, 175, 55, 0.22);
}

.st-row:not(.st-head):hover {
  background: rgba(212, 175, 55, 0.05);
}

.st-row .num {
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.st-km {
  font-family: var(--serif);
  font-size: 13px;
  color: var(--gold-dim);
}

.st-pace {
  font-family: var(--serif);
  font-size: 13.5px;
  color: #f2ead6;
}

.st-level {
  display: inline-flex;
  align-items: center;
  color: #b9bfcc;
}

.dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 6px;
  border-radius: 50%;
  vertical-align: middle;
}

.zone-chip {
  display: inline-block;
  padding: 0 6px;
  font-size: 11px;
  font-style: normal;
  line-height: 17px;
  border: 1px solid;
  border-radius: 9px;
  opacity: 0.95;
}

.empty {
  padding: 22px 0;
  font-size: 12.5px;
  text-align: center;
  color: #6f7787;
}

/* ============ 移动端分段卡片 ============ */
.split-cards {
  margin-top: 10px;
}

.split-card {
  padding: 10px 2px;
  border-bottom: 1px solid var(--hair);
}

.split-card:last-child {
  border-bottom: none;
}

.sc-head {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.sc-km {
  font-size: 11.5px;
  letter-spacing: 0.4px;
  color: #808a9b;
}

.sc-pace {
  font-family: var(--serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--gold-soft);
  font-variant-numeric: tabular-nums;
}

.sc-level {
  display: inline-flex;
  align-items: center;
  font-size: 11.5px;
  color: #a9b0bd;
}

.sc-zone {
  margin-left: auto;
}

.sc-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  margin-top: 5px;
  font-size: 11.5px;
  color: #808a9b;
  font-variant-numeric: tabular-nums;
}

/* ============ 页脚 ============ */
.rd-foot {
  margin-top: 16px;
  font-size: 11px;
  letter-spacing: 0.6px;
  text-align: center;
  color: rgba(139, 147, 163, 0.45);
}

/* ============ 响应式 ============ */
@media (max-width: 1024px) {
  .rd-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 767px) {
  .rd-wrap {
    padding: 14px 14px 28px;
  }

  .rd-title {
    font-size: 20px;
  }

  .map {
    height: 300px;
  }

  .panel {
    padding: 12px 12px 14px;
  }

  .kpi .v {
    font-size: 19px;
  }

  .kpi .l {
    font-size: 10px;
    letter-spacing: 0.6px;
  }
}

/* ============ 沉浸式：隐藏有来后台外壳 ============ */
:global(body.run-immersive .layout-sidebar),
:global(body.run-immersive .layout-navbar),
:global(body.run-immersive .layout-tabs) {
  display: none !important;
}

:global(body.run-immersive .layout-main) {
  margin-left: 0 !important;
  background: #07090c;
}

:global(body.run-immersive .layout-content) {
  height: 100vh !important;
  background: #07090c;
}
</style>
