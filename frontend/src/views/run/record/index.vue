<template>
  <div class="page-container">
    <el-card shadow="never">
      <div class="run-toolbar">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 260px"
          @change="handleQuery"
        />
        <div class="spacer"></div>
        <el-upload
          :show-file-list="false"
          :http-request="handleUpload"
          accept=".gpx"
          :disabled="uploading"
        >
          <el-button type="primary" :loading="uploading">导入 GPX 轨迹</el-button>
        </el-upload>
        <el-upload
          :show-file-list="false"
          :http-request="handleAppleUpload"
          accept=".zip"
          :disabled="appleUploading"
        >
          <el-button :loading="appleUploading">导入 Apple 健康数据</el-button>
        </el-upload>
        <el-button @click="fetchData">刷新</el-button>
      </div>

      <el-table
        v-loading="loading"
        :data="list"
        border
        stripe
        height="560"
        style="width: 100%"
        @row-dblclick="goDetail"
      >
        <el-table-column prop="title" label="名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="startTime" label="开始时间" width="175" />
        <el-table-column label="距离" width="100" align="right">
          <template #default="{ row }">{{ (row.distanceM / 1000).toFixed(2) }} km</template>
        </el-table-column>
        <el-table-column label="用时" width="110" align="right">
          <template #default="{ row }">{{ fmtDuration(row.durationS) }}</template>
        </el-table-column>
        <el-table-column label="平均配速" width="110" align="right">
          <template #default="{ row }">{{ fmtPace(row.avgPace) }}</template>
        </el-table-column>
        <el-table-column label="平均心率" width="100" align="right">
          <template #default="{ row }">{{ row.avgHr ?? "-" }}</template>
        </el-table-column>
        <el-table-column label="爬升" width="90" align="right">
          <template #default="{ row }">{{ row.elevationGain ?? 0 }} m</template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="90" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row as RunRecordItem)">分析详情</el-button>
            <el-button link type="danger" @click="handleDelete(row as RunRecordItem)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有跑步记录，点右上角导入 GPX 文件试试" />
        </template>
      </el-table>

      <div class="run-pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="fetchData"
          @size-change="fetchData"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import RunAPI from "@/api/run";
import type { RunRecordItem } from "@/api/run/types";

const router = useRouter();
const loading = ref(false);
const uploading = ref(false);
const appleUploading = ref(false);
const list = ref<RunRecordItem[]>([]);
const total = ref(0);
const dateRange = ref<[string, string] | null>(null);

const query = reactive({
  pageNum: 1,
  pageSize: 10,
});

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
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return `${m}'${String(s).padStart(2, "0")}"`;
}

async function fetchData() {
  loading.value = true;
  try {
    const page = await RunAPI.getPage({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      startDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1],
    });
    list.value = page.list ?? [];
    total.value = page.total ?? 0;
  } finally {
    loading.value = false;
  }
}

function handleQuery() {
  query.pageNum = 1;
  fetchData();
}

async function handleUpload(options: any) {
  uploading.value = true;
  try {
    const res = await RunAPI.importGpx(options.file);
    ElMessage.success(
      `${res.message}：${(res.distanceM / 1000).toFixed(2)} km / ${res.splitCount} 个分段 / 用时 ${res.costMs} ms`
    );
    handleQuery();
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : "导入失败");
  } finally {
    uploading.value = false;
  }
}

async function handleAppleUpload(options: any) {
  appleUploading.value = true;
  try {
    const res = await RunAPI.importAppleHealth(options.file, 20);
    ElMessage.success(res.message);
    if (res.imported > 0) {
      handleQuery();
    }
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : "导入失败");
  } finally {
    appleUploading.value = false;
  }
}

function goDetail(row: RunRecordItem) {
  router.push(`/run/record/${row.id}`);
}

async function handleDelete(row: RunRecordItem) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.title}」这条记录吗？`, "提示", { type: "warning" });
  } catch {
    return;
  }
  await RunAPI.deleteRecord(row.id);
  ElMessage.success("已删除");
  fetchData();
}

onMounted(fetchData);
</script>

<style scoped>
.run-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.run-toolbar .spacer {
  flex: 1;
}

.run-pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
</style>
