<template>
  <div v-loading="loading" class="page-container">
    <div class="run-head">
      <el-button link type="primary" @click="router.back()">← 返回列表</el-button>
      <span class="run-title">{{ record?.title || "跑步记录" }}</span>
      <span class="run-sub">{{ record?.startTime }}</span>
    </div>

    <el-row :gutter="12">
      <el-col :xs="24" :md="15">
        <el-card shadow="never" class="card">
          <div id="run-map" class="map"></div>
          <div class="legend">
            <span v-for="(c, i) in PACE_COLORS" :key="i" class="legend-item">
              <i :style="{ background: c }"></i>{{ PACE_LABELS[i] }}
            </span>
            <span class="legend-tip">轨迹按公里分段着色：越绿越快</span>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="9">
        <el-card shadow="never" class="card">
          <div class="kpi-grid">
            <div class="kpi">
              <div class="v">{{ km }}</div>
              <div class="l">距离 km</div>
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
              <div class="v">{{ record?.avgHr ?? "-" }}</div>
              <div class="l">平均心率</div>
            </div>
            <div class="kpi">
              <div class="v">{{ record?.maxHr ?? "-" }}</div>
              <div class="l">最大心率</div>
            </div>
            <div class="kpi">
              <div class="v">{{ record?.elevationGain ?? 0 }}<small>m</small></div>
              <div class="l">累计爬升</div>
            </div>
          </div>
        </el-card>
        <el-card shadow="never" class="card mt12">
          <div class="card-title">心率区间分布（Karvonen 储备心率法）</div>
          <ECharts :options="zoneOption" height="215px" />
          <div class="zone-tip">
            最大心率 {{ detail?.maxHrSetting }} / 静息心率 {{ detail?.restingHrSetting }}，来自跑者画像
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="card mt12">
      <div class="card-title">分段配速与心率</div>
      <ECharts :options="splitOption" :height="isMobile ? '200px' : '190px'" />
      <el-table v-if="!isMobile" :data="splits" border size="small" class="mt8">
        <el-table-column prop="kmIndex" label="公里" width="70" />
        <el-table-column label="本段距离" width="100" align="right">
          <template #default="{ row }">{{ row.distanceM }} m</template>
        </el-table-column>
        <el-table-column label="用时" width="100" align="right">
          <template #default="{ row }">{{ fmtDuration(row.durationS) }}</template>
        </el-table-column>
        <el-table-column label="配速" width="100" align="right">
          <template #default="{ row }">{{ fmtPace(row.paceSPerKm) }}</template>
        </el-table-column>
        <el-table-column label="配速评价" width="130">
          <template #default="{ row }">
            <span class="dot" :style="{ background: PACE_COLORS[(row.paceLevel ?? 3) - 1] }"></span>
            {{ PACE_LABELS[(row.paceLevel ?? 3) - 1] }}
          </template>
        </el-table-column>
        <el-table-column label="平均心率" width="100" align="right">
          <template #default="{ row }">{{ row.avgHr ?? "-" }}</template>
        </el-table-column>
        <el-table-column label="最大心率" width="100" align="right">
          <template #default="{ row }">{{ row.maxHr ?? "-" }}</template>
        </el-table-column>
        <el-table-column label="心率区间" width="100">
          <template #default="{ row }">{{ row.hrZone ? `Z${row.hrZone}` : "-" }}</template>
        </el-table-column>
        <el-table-column label="爬升" width="90" align="right">
          <template #default="{ row }">{{ row.elevationGain ?? 0 }} m</template>
        </el-table-column>
      </el-table>
      <div v-else class="split-cards">
        <div v-for="row in splits" :key="row.kmIndex" class="split-card">
          <div class="sc-head">
            <span class="sc-km">第 {{ row.kmIndex }} 公里</span>
            <span class="sc-pace">{{ fmtPace(row.paceSPerKm) }}</span>
            <span class="sc-level">
              <i class="dot" :style="{ background: PACE_COLORS[(row.paceLevel ?? 3) - 1] }"></i>
              {{ PACE_LABELS[(row.paceLevel ?? 3) - 1] }}
            </span>
            <span
              v-if="row.hrZone"
              class="sc-zone"
              :style="{ color: ZONE_COLORS[(row.hrZone ?? 1) - 1], borderColor: ZONE_COLORS[(row.hrZone ?? 1) - 1] }"
            >
              Z{{ row.hrZone }}
            </span>
          </div>
          <div class="sc-meta">
            <span>{{ row.distanceM }} m</span>
            <span>用时 {{ fmtDuration(row.durationS) }}</span>
            <span>心率 {{ row.avgHr ?? "-" }}/{{ row.maxHr ?? "-" }}</span>
            <span>爬升 {{ row.elevationGain ?? 0 }} m</span>
          </div>
        </div>
        <div v-if="!splits.length" class="sc-empty">暂无分段数据</div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import ECharts from "@/components/ECharts/index.vue";
import RunAPI from "@/api/run";
import type { RunRecordDetail, RunSplitItem } from "@/api/run/types";
import { haversine, loadBaiduMap } from "@/utils/baidu-map";

const PACE_COLORS = ["#16a34a", "#84cc16", "#f59e0b", "#f97316", "#dc2626"];
const PACE_LABELS = ["很快", "快", "中等", "慢", "很慢"];
const ZONE_NAMES = ["热身", "燃脂", "有氧", "阈值", "无氧"];
const ZONE_COLORS = ["#94a3b8", "#38bdf8", "#22c55e", "#f59e0b", "#ef4444"];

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

/** 心率区间分布柱状图 */
const zoneOption = computed(() => {
  const zs = detail.value?.zoneSeconds ?? {};
  const data = [1, 2, 3, 4, 5].map((z) => Math.round((Number(zs[z]) || 0) / 60));
  const total = data.reduce((a, b) => a + b, 0) || 1;
  return {
    grid: { left: 40, right: 16, top: 24, bottom: 28 },
    tooltip: {
      trigger: "axis",
      formatter: (p: any) => `${p[0].name}：${p[0].value} 分钟（${((p[0].value / total) * 100).toFixed(0)}%）`,
    },
    xAxis: {
      type: "category",
      data: ZONE_NAMES.map((n, i) => `Z${i + 1} ${n}`),
      axisLabel: { fontSize: 11 },
    },
    yAxis: { type: "value", name: "分钟", axisLabel: { fontSize: 11 } },
    series: [
      {
        type: "bar",
        barWidth: "52%",
        data: data.map((v, i) => ({ value: v, itemStyle: { color: ZONE_COLORS[i] } })),
        label: { show: true, position: "top", fontSize: 11 },
      },
    ],
  };
});

/** 分段配速 + 心率双轴折线 */
const splitOption = computed(() => {
  const s = splits.value;
  const m = isMobile.value;
  return {
    grid: m ? { left: 34, right: 34, top: 28, bottom: 18 } : { left: 48, right: 48, top: 32, bottom: 24 },
    tooltip: { trigger: "axis", confine: true },
    legend: {
      data: ["配速", "平均心率"],
      top: 0,
      itemWidth: m ? 14 : 25,
      itemHeight: m ? 8 : 14,
      textStyle: { fontSize: m ? 10 : 11 },
    },
    xAxis: {
      type: "category",
      data: s.map((i) => `${i.kmIndex}km`),
      axisLabel: { fontSize: m ? 10 : 11, interval: s.length > 8 ? "auto" : 0 },
    },
    yAxis: [
      { type: "value", name: m ? "" : "秒/km", inverse: true, axisLabel: { fontSize: m ? 10 : 11 } },
      { type: "value", name: m ? "" : "bpm", axisLabel: { fontSize: m ? 10 : 11 } },
    ],
    series: [
      {
        name: "配速",
        type: "line",
        smooth: true,
        data: s.map((i) => i.paceSPerKm),
        itemStyle: { color: "#c0392b" },
        lineStyle: { width: 2 },
      },
      {
        name: "平均心率",
        type: "line",
        yAxisIndex: 1,
        smooth: true,
        data: s.map((i) => i.avgHr),
        itemStyle: { color: "#2563eb" },
        lineStyle: { width: 2 },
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

onMounted(async () => {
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

onBeforeUnmount(() => {
  map = null;
  mq?.removeEventListener("change", onMediaChange);
});
</script>

<style scoped>
/* 详情页内容比一屏高：父级 .page-container 默认 height:100% + flex 列布局会把卡片压缩
   （分段卡片被压到 2px 看不见），这里改成随内容撑开，交给外层滚动 */
.page-container {
  height: auto;
  min-height: 100%;
}

.run-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.run-title {
  font-size: 16px;
  font-weight: 600;
}

.run-sub {
  color: #909399;
  font-size: 13px;
}

.card {
  margin-bottom: 0;
}

.mt12 {
  margin-top: 12px;
}

.mt8 {
  margin-top: 8px;
}

.map {
  width: 100%;
  height: 520px;
  border-radius: 4px;
  overflow: hidden;
  background: #f5f7fa;
}

.legend {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 10px;
  font-size: 12px;
  color: #606266;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.legend-item i {
  display: inline-block;
  width: 18px;
  height: 6px;
  border-radius: 3px;
}

.legend-tip {
  margin-left: auto;
  color: #909399;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px 8px;
}

.kpi {
  text-align: center;
}

.kpi .v {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.kpi .v small {
  font-size: 12px;
  font-weight: 400;
  margin-left: 2px;
}

.kpi .l {
  margin-top: 2px;
  font-size: 12px;
  color: #909399;
}

.card-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 8px;
  color: #303133;
}

.zone-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
  text-align: right;
}

.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 5px;
  vertical-align: middle;
}

.split-cards {
  margin-top: 8px;
}

.split-card {
  padding: 9px 2px;
  border-bottom: 1px solid #ebeef5;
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
  font-size: 12px;
  color: #909399;
}

.sc-pace {
  font-size: 17px;
  font-weight: 600;
  color: #303133;
  font-variant-numeric: tabular-nums;
}

.sc-level {
  display: inline-flex;
  align-items: center;
  font-size: 12px;
  color: #606266;
}

.sc-zone {
  margin-left: auto;
  padding: 0 6px;
  border: 1px solid;
  border-radius: 10px;
  font-size: 11px;
  line-height: 16px;
}

.sc-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}

.sc-empty {
  padding: 12px 0;
  text-align: center;
  font-size: 12px;
  color: #909399;
}
</style>
