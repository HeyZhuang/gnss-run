<template>
  <div class="page-container">
    <!-- 计划列表 -->
    <template v-if="!detail">
      <el-card shadow="never">
        <div class="toolbar">
          <el-button type="primary" @click="openCreate">新建周期化训练计划</el-button>
          <el-button @click="fetchPlans">刷新</el-button>
        </div>
        <el-table v-loading="loading" :data="plans" border stripe>
          <el-table-column prop="name" label="计划名称" min-width="200" show-overflow-tooltip />
          <el-table-column prop="goalLabel" label="目标" width="110" />
          <el-table-column prop="weeks" label="周期" width="80" align="center">
            <template #default="{ row }">{{ row.weeks }} 周</template>
          </el-table-column>
          <el-table-column label="起止日期" width="210">
            <template #default="{ row }">{{ row.startDate }} ~ {{ row.endDate }}</template>
          </el-table-column>
          <el-table-column label="总跑量" width="110" align="right">
            <template #default="{ row }">{{ row.totalDistanceKm ?? 0 }} km</template>
          </el-table-column>
          <el-table-column label="进度" width="170">
            <template #default="{ row }">
              <el-progress :percentage="row.progress" :stroke-width="10" />
              <div class="sub">已完成 {{ row.doneItems }} / {{ row.runItems }} 节</div>
            </template>
          </el-table-column>
          <el-table-column prop="statusLabel" label="状态" width="90" align="center" />
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail((row as TrainPlan).id)">查看课表</el-button>
              <el-button v-if="row.status === 0" link type="success" @click="handleStart(row as TrainPlan)">开始</el-button>
              <el-button link type="danger" @click="handleDelete(row as TrainPlan)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty description="还没有训练计划，点左上角新建一个周期化计划" />
          </template>
        </el-table>
      </el-card>
    </template>

    <!-- 计划详情 -->
    <template v-else>
      <el-card shadow="never">
        <div class="detail-head">
          <el-button link type="primary" @click="backToList">← 返回计划列表</el-button>
          <span class="title">{{ detail.plan.name }}</span>
          <el-tag size="small">{{ detail.plan.statusLabel }}</el-tag>
          <el-tag size="small" type="info">{{ detail.plan.goalLabel }}</el-tag>
          <div class="spacer"></div>
          <el-button size="small" @click="handleAutoMatch" :loading="matching">自动匹配跑步记录</el-button>
          <el-button size="small" type="primary" @click="reloadDetail">刷新</el-button>
        </div>
        <div class="meta">
          <span>{{ detail.plan.startDate }} ~ {{ detail.plan.endDate }}（{{ detail.plan.weeks }} 周）</span>
          <span>总跑量 {{ detail.plan.totalDistanceKm ?? 0 }} km</span>
          <span>进度 {{ detail.plan.progress }}%（{{ detail.plan.doneItems }}/{{ detail.plan.runItems }}）</span>
          <span>当前第 {{ detail.plan.currentWeek }} 周</span>
          <span v-if="detail.plan.description" class="desc">{{ detail.plan.description }}</span>
        </div>
      </el-card>

      <el-card shadow="never" class="mt12">
        <div class="week-tabs">
          <button
            v-for="w in detail.weeks"
            :key="w.weekIndex"
            type="button"
            class="week-tab"
            :class="{ active: w.weekIndex === activeWeek }"
            @click="activeWeek = w.weekIndex"
          >
            <span class="wk">第 {{ w.weekIndex }} 周</span>
            <span class="ph">{{ w.phaseLabel }}</span>
            <span class="km">{{ w.totalKm }} km</span>
          </button>
        </div>

        <el-table :data="weekItems" border size="small" class="mt12">
          <el-table-column label="日期" width="120">
            <template #default="{ row }">
              <div>{{ row.planDate }}</div>
              <div class="sub">{{ row.dayLabel }}</div>
            </template>
          </el-table-column>
          <el-table-column label="课次" width="110">
            <template #default="{ row }">
              <el-tag size="small" :type="tagType(row.itemType)">{{ row.itemLabel }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="目标距离" width="100" align="right">
            <template #default="{ row }">{{ row.targetDistanceM ? (row.targetDistanceM / 1000).toFixed(1) + " km" : "-" }}</template>
          </el-table-column>
          <el-table-column label="目标配速" width="130" align="center">
            <template #default="{ row }">{{ row.paceRange || "-" }}</template>
          </el-table-column>
          <el-table-column label="预计时长" width="100" align="center">
            <template #default="{ row }">{{ row.targetDurationS ? fmtDuration(row.targetDurationS) : "-" }}</template>
          </el-table-column>
          <el-table-column prop="note" label="训练要点" min-width="220" show-overflow-tooltip />
          <el-table-column label="状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.status === 1" size="small" type="success">已完成</el-tag>
              <el-tag v-else-if="row.status === 2" size="small" type="info">已跳过</el-tag>
              <span v-else class="sub">待完成</span>
              <div v-if="row.matchedRecordId" class="sub">匹配 {{ row.matchScore }} 分</div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <template v-if="row.itemType !== 'REST'">
                <el-button v-if="row.status !== 1" link type="success" @click="setStatus(row as TrainPlanItem, 1)">完成</el-button>
                <el-button v-if="row.status !== 2" link type="info" @click="setStatus(row as TrainPlanItem, 2)">跳过</el-button>
                <el-button v-if="row.status !== 0" link @click="setStatus(row as TrainPlanItem, 0)">重置</el-button>
              </template>
              <span v-else class="sub">休息日</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </template>

    <!-- 新建计划对话框 -->
    <el-dialog v-model="createVisible" title="新建周期化训练计划" width="520px">
      <el-form label-width="90px">
        <el-form-item label="目标赛事">
          <el-select v-model="createForm.goalType" style="width: 100%">
            <el-option label="5 公里" value="5K" />
            <el-option label="10 公里" value="10K" />
            <el-option label="半程马拉松" value="HM" />
            <el-option label="全程马拉松" value="FM" />
          </el-select>
        </el-form-item>
        <el-form-item label="周期（周）">
          <el-input-number v-model="createForm.weeks" :min="2" :max="24" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="开始日期">
          <el-date-picker v-model="createForm.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          <div class="sub">建议选择周一，课表按周一到周日排布</div>
        </el-form-item>
        <el-form-item label="计划名称">
          <el-input v-model="createForm.name" placeholder="留空自动生成，如「10 公里 8 周训练计划」" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="createForm.description" type="textarea" :rows="2" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreate">生成课表</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import RunAPI from "@/api/run";
import type { TrainPlan, TrainPlanDetail, TrainPlanItem } from "@/api/run/types";

const loading = ref(false);
const creating = ref(false);
const matching = ref(false);
const plans = ref<TrainPlan[]>([]);
const detail = ref<TrainPlanDetail | null>(null);
const activeWeek = ref(1);
const createVisible = ref(false);

const createForm = reactive({
  goalType: "10K",
  weeks: 8,
  startDate: nextMonday(),
  name: "",
  description: "",
});

function nextMonday() {
  const d = new Date();
  const day = d.getDay();
  const diff = (8 - day) % 7 || 7;
  d.setDate(d.getDate() + diff);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

const weekItems = computed<TrainPlanItem[]>(
  () => detail.value?.items.filter((it) => it.weekIndex === activeWeek.value) ?? [],
);

function tagType(type: string) {
  switch (type) {
    case "EASY":
      return "success";
    case "TEMPO":
      return "warning";
    case "INTERVAL":
      return "danger";
    case "LSD":
      return "primary";
    default:
      return "info";
  }
}

function fmtDuration(sec: number) {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return s ? `${m}分${s}秒` : `${m} 分钟`;
}

async function fetchPlans() {
  loading.value = true;
  try {
    plans.value = await RunAPI.getPlans();
  } finally {
    loading.value = false;
  }
}

async function openDetail(id: string) {
  detail.value = await RunAPI.getPlanDetail(id);
  const today = new Date().toISOString().slice(0, 10);
  const cur = detail.value.items.find((it) => it.planDate >= today);
  activeWeek.value = cur?.weekIndex ?? detail.value.plan.currentWeek ?? 1;
  window.scrollTo({ top: 0 });
}

async function reloadDetail() {
  if (detail.value) await openDetail(detail.value.plan.id);
}

function backToList() {
  detail.value = null;
  fetchPlans();
}

function openCreate() {
  createVisible.value = true;
}

async function handleCreate() {
  if (!createForm.startDate) {
    ElMessage.warning("请选择开始日期");
    return;
  }
  creating.value = true;
  try {
    detail.value = await RunAPI.createPlan({ ...createForm, name: createForm.name || undefined });
    activeWeek.value = 1;
    createVisible.value = false;
    ElMessage.success("已生成训练课表");
    createForm.name = "";
    createForm.description = "";
  } finally {
    creating.value = false;
  }
}

async function handleStart(row: TrainPlan) {
  await RunAPI.startPlan(row.id);
  ElMessage.success("计划已开始");
  fetchPlans();
}

async function handleDelete(row: TrainPlan) {
  await ElMessageBox.confirm(`确定删除计划「${row.name}」？课表将一并删除。`, "提示", { type: "warning" });
  await RunAPI.deletePlan(row.id);
  ElMessage.success("已删除");
  fetchPlans();
}

async function setStatus(row: TrainPlanItem, status: number) {
  await RunAPI.updatePlanItem(row.id, status);
  await reloadDetail();
}

async function handleAutoMatch() {
  if (!detail.value) return;
  matching.value = true;
  try {
    const n = await RunAPI.autoMatchPlan(detail.value.plan.id);
    ElMessage.success(n > 0 ? `已自动匹配 ${n} 条跑步记录` : "没有找到可匹配的跑步记录");
    await reloadDetail();
  } finally {
    matching.value = false;
  }
}

onMounted(fetchPlans);
</script>

<style scoped lang="scss">
.toolbar {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
}
.sub {
  font-size: 12px;
  opacity: 0.6;
  line-height: 1.5;
}
.detail-head {
  display: flex;
  align-items: center;
  gap: 8px;
  .title {
    font-size: 16px;
    font-weight: 600;
  }
  .spacer {
    flex: 1;
  }
}
.meta {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  opacity: 0.8;
}
.week-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.week-tab {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 6px 12px;
  border: 1px solid var(--el-border-color);
  border-radius: 6px;
  background: transparent;
  cursor: pointer;
  font-size: 12px;
  line-height: 1.5;
  color: inherit;
  .wk {
    font-weight: 600;
  }
  .ph,
  .km {
    opacity: 0.7;
  }
  &.active {
    border-color: var(--el-color-primary);
    color: var(--el-color-primary);
    background: var(--el-color-primary-light-9);
  }
}
.mt12 {
  margin-top: 12px;
}
</style>
