<template>
  <div class="page-container">
    <el-row :gutter="12">
      <el-col :xs="24" :md="10">
        <el-card shadow="never" v-loading="loading">
          <template #header>
            <div class="card-head">
              <span>跑者画像</span>
              <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
            </div>
          </template>
          <el-form label-width="96px" label-position="left">
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio :value="1">男</el-radio>
                <el-radio :value="2">女</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="出生日期">
              <el-date-picker
                v-model="form.birthDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="用于估算最大心率"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="身高 (cm)">
              <el-input-number v-model="form.heightCm" :min="100" :max="230" :step="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="体重 (kg)">
              <el-input-number v-model="form.weightKg" :min="25" :max="200" :step="0.5" :precision="1" controls-position="right" style="width: 100%" />
            </el-form-item>
            <el-form-item label="最大心率">
              <el-input-number v-model="form.maxHr" :min="120" :max="230" :step="1" controls-position="right" style="width: 100%" />
              <div class="tip">留空则按 208 − 0.7×年龄 估算</div>
            </el-form-item>
            <el-form-item label="静息心率">
              <el-input-number v-model="form.restingHr" :min="30" :max="100" :step="1" controls-position="right" style="width: 100%" />
              <div class="tip">晨起安静状态下的心率，默认 60</div>
            </el-form-item>
            <el-form-item label="周跑量目标">
              <el-input-number v-model="form.weeklyGoalKm" :min="0" :max="300" :step="5" controls-position="right" style="width: 100%" />
              <div class="tip">单位 km，用于评估本周完成度</div>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="14">
        <el-card shadow="never" class="mb12">
          <div class="kpi-grid">
            <div class="kpi">
              <div class="v">{{ profile?.bmi ?? "-" }}</div>
              <div class="l">BMI</div>
            </div>
            <div class="kpi">
              <div class="v">{{ profile?.maxHrEffective ?? "-" }}<small>bpm</small></div>
              <div class="l">最大心率（生效）</div>
            </div>
            <div class="kpi">
              <div class="v">{{ profile?.restingHrEffective ?? "-" }}<small>bpm</small></div>
              <div class="l">静息心率</div>
            </div>
            <div class="kpi">
              <div class="v">{{ profile?.weeklyKm ?? 0 }}<small>km</small></div>
              <div class="l">近 7 天跑量</div>
            </div>
            <div class="kpi">
              <div class="v">{{ profile?.totalKm ?? 0 }}<small>km</small></div>
              <div class="l">累计跑量</div>
            </div>
            <div class="kpi">
              <div class="v">{{ profile?.totalRuns ?? 0 }}<small>次</small></div>
              <div class="l">累计跑步</div>
            </div>
          </div>
          <div v-if="profile && profile.weeklyGoalKm" class="goal">
            <div class="goal-head">
              <span>本周目标进度</span>
              <span>{{ profile.weeklyKm }} / {{ profile.weeklyGoalKm }} km（{{ profile.weeklyGoalPercent ?? 0 }}%）</span>
            </div>
            <el-progress :percentage="Math.min(100, profile.weeklyGoalPercent ?? 0)" :stroke-width="14" :show-text="false" />
          </div>
        </el-card>

        <el-card shadow="never">
          <template #header>心率区间（Karvonen 储备心率法）</template>
          <el-table :data="profile?.zones ?? []" border size="small">
            <el-table-column label="区间" width="70">
              <template #default="{ row }">Z{{ row.zone }}</template>
            </el-table-column>
            <el-table-column prop="name" label="名称" width="120" />
            <el-table-column label="心率范围" width="140">
              <template #default="{ row }">{{ row.minHr }} - {{ row.maxHr }} bpm</template>
            </el-table-column>
            <el-table-column prop="desc" label="训练意义" />
          </el-table>
          <div class="tip mt8">区间由「最大心率 − 静息心率」× 强度百分比 + 静息心率计算，保存画像后自动刷新。</div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import RunAPI from "@/api/run";
import type { RunProfile, RunProfileForm } from "@/api/run/types";

const loading = ref(false);
const saving = ref(false);
const profile = ref<RunProfile | null>(null);

const form = reactive<RunProfileForm>({
  gender: 1,
  birthDate: null,
  heightCm: null,
  weightKg: null,
  maxHr: null,
  restingHr: null,
  weeklyGoalKm: 30,
});

async function fetchProfile() {
  loading.value = true;
  try {
    const data = await RunAPI.getProfile();
    profile.value = data;
    form.gender = data.gender ?? 1;
    form.birthDate = data.birthDate ?? null;
    form.heightCm = data.heightCm ?? null;
    form.weightKg = data.weightKg ?? null;
    form.maxHr = data.maxHr ?? null;
    form.restingHr = data.restingHr ?? null;
    form.weeklyGoalKm = data.weeklyGoalKm ?? 30;
  } finally {
    loading.value = false;
  }
}

async function handleSave() {
  saving.value = true;
  try {
    const data = await RunAPI.saveProfile({ ...form });
    profile.value = data;
    ElMessage.success("画像已保存");
  } finally {
    saving.value = false;
  }
}

onMounted(fetchProfile);
</script>

<style scoped lang="scss">
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}
.kpi {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 12px;
  text-align: center;
  .v {
    font-size: 20px;
    font-weight: 600;
    small {
      font-size: 12px;
      font-weight: 400;
      margin-left: 2px;
      opacity: 0.7;
    }
  }
  .l {
    font-size: 12px;
    opacity: 0.7;
    margin-top: 4px;
  }
}
.goal {
  margin-top: 14px;
  .goal-head {
    display: flex;
    justify-content: space-between;
    font-size: 13px;
    margin-bottom: 6px;
  }
}
.tip {
  font-size: 12px;
  opacity: 0.65;
  line-height: 1.6;
}
.mt8 {
  margin-top: 8px;
}
.mb12 {
  margin-bottom: 12px;
}
</style>
