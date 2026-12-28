<template>
  <div class="page-container" v-loading="loading">
    <el-row :gutter="12">
      <el-col :xs="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="stat-l">长期负荷 CTL（42天）</div>
          <div class="stat-v">{{ load?.ctl ?? 0 }}</div>
          <div class="stat-s">体能 · 慢性训练负荷</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="stat-l">短期负荷 ATL（7天）</div>
          <div class="stat-v">{{ load?.atl ?? 0 }}</div>
          <div class="stat-s">疲劳 · 急性训练负荷</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="stat-l">训练状态 TSB = CTL − ATL</div>
          <div class="stat-v" :class="tsbClass">{{ load?.tsb ?? 0 }}</div>
          <div class="stat-s">{{ load?.statusText || "-" }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :md="6">
        <el-card shadow="never" class="stat">
          <div class="stat-l">近 7 天 TRIMP</div>
          <div class="stat-v">{{ load?.weeklyTrimp ?? 0 }}</div>
          <div class="stat-s">
            较上周
            <span :class="(load?.weeklyChange ?? 0) >= 0 ? 'up' : 'down'">
              {{ load?.weeklyChange === null ? "-" : (load?.weeklyChange ?? 0) + "%" }}
            </span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="mt12">
      <template #header>
        <div class="card-head">
          <span>训练负荷曲线（TRIMP → CTL / ATL / TSB）</span>
          <el-radio-group v-model="days" size="small" @change="fetchData">
            <el-radio-button :value="30">30天</el-radio-button>
            <el-radio-button :value="60">60天</el-radio-button>
            <el-radio-button :value="90">90天</el-radio-button>
            <el-radio-button :value="180">180天</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      <ECharts :options="chartOption" height="360px" />
      <div class="advice">
        <span class="advice-tag">训练建议</span>
        {{ load?.advice || "暂无数据，先去导入几条跑步记录" }}
      </div>
    </el-card>

    <el-card shadow="never" class="mt12">
      <template #header>负荷说明</template>
      <div class="explain">
        <p><b>TRIMP</b>（训练冲量）：按每次跑步的时长与心率强度（储备心率比）加权得出，心率越高、时间越长，负荷越大。</p>
        <p><b>CTL</b>（体能）：TRIMP 的 42 天指数移动平均，反映长期训练积累。</p>
        <p><b>ATL</b>（疲劳）：TRIMP 的 7 天指数移动平均，反映近期疲劳。</p>
        <p><b>TSB</b>（状态）：CTL − ATL。正值表示状态新鲜，负值表示疲劳累积；-10 ~ +5 为较理想的训练区间。</p>
        <p class="muted">本周训练 {{ load?.sessions ?? 0 }} 次，单次平均 TRIMP {{ load?.avgTrimp ?? 0 }}，最高 {{ load?.maxTrimp ?? 0 }}。</p>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import ECharts from "@/components/ECharts/index.vue";
import RunAPI from "@/api/run";
import type { RunLoad } from "@/api/run/types";

const loading = ref(false);
const days = ref(90);
const load = ref<RunLoad | null>(null);

const tsbClass = computed(() => {
  const t = load.value?.tsb ?? 0;
  if (t < -20) return "danger";
  if (t < -10) return "warn";
  if (t > 15) return "ok";
  return "";
});

const chartOption = computed(() => {
  const s = load.value?.series ?? [];
  return {
    tooltip: { trigger: "axis" },
    legend: { data: ["CTL 体能", "ATL 疲劳", "TSB 状态", "TRIMP"] },
    grid: { left: 40, right: 50, top: 40, bottom: 30 },
    xAxis: { type: "category", data: s.map((p) => p.date), axisLabel: { fontSize: 10 } },
    yAxis: [
      { type: "value", name: "负荷", axisLabel: { fontSize: 10 } },
      { type: "value", name: "TSB", axisLabel: { fontSize: 10 } },
    ],
    series: [
      {
        name: "TRIMP",
        type: "bar",
        data: s.map((p) => p.trimp),
        itemStyle: { color: "rgba(144,147,153,0.35)" },
        barMaxWidth: 8,
      },
      {
        name: "CTL 体能",
        type: "line",
        smooth: true,
        showSymbol: false,
        data: s.map((p) => p.ctl),
        itemStyle: { color: "#409eff" },
        lineStyle: { width: 2 },
      },
      {
        name: "ATL 疲劳",
        type: "line",
        smooth: true,
        showSymbol: false,
        data: s.map((p) => p.atl),
        itemStyle: { color: "#e6a23c" },
        lineStyle: { width: 2 },
      },
      {
        name: "TSB 状态",
        type: "line",
        yAxisIndex: 1,
        smooth: true,
        showSymbol: false,
        data: s.map((p) => p.tsb),
        itemStyle: { color: "#67c23a" },
        lineStyle: { width: 1.5, type: "dashed" },
      },
    ],
  };
});

async function fetchData() {
  loading.value = true;
  try {
    load.value = await RunAPI.getLoad(days.value);
  } finally {
    loading.value = false;
  }
}

onMounted(fetchData);
</script>

<style scoped lang="scss">
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stat {
  text-align: center;
  .stat-l {
    font-size: 12px;
    opacity: 0.7;
  }
  .stat-v {
    font-size: 26px;
    font-weight: 700;
    margin: 6px 0;
    &.danger {
      color: #f56c6c;
    }
    &.warn {
      color: #e6a23c;
    }
    &.ok {
      color: #67c23a;
    }
  }
  .stat-s {
    font-size: 12px;
    opacity: 0.75;
  }
}
.up {
  color: #f56c6c;
}
.down {
  color: #67c23a;
}
.advice {
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: 6px;
  background: var(--el-fill-color-light);
  font-size: 13px;
  line-height: 1.7;
  .advice-tag {
    display: inline-block;
    font-size: 12px;
    padding: 1px 8px;
    border-radius: 10px;
    margin-right: 6px;
    background: var(--el-color-primary-light-9);
    color: var(--el-color-primary);
  }
}
.explain p {
  font-size: 13px;
  line-height: 1.8;
  margin: 0 0 4px;
  opacity: 0.85;
}
.explain p.muted {
  opacity: 0.6;
}
.mt12 {
  margin-top: 12px;
}
</style>
