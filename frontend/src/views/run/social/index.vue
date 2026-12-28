<template>
  <div class="page-container">
    <el-row :gutter="12">
      <el-col :xs="24" :md="16">
        <!-- 发布动态 -->
        <el-card shadow="never" class="mb12">
          <div class="publish">
            <el-input
              v-model="postContent"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="今天跑了什么？记录一下感受，或吐槽一下天气…"
            />
            <div class="publish-bar">
              <el-select v-model="postRecordId" clearable placeholder="关联一条跑步记录（可选）" style="width: 300px">
                <el-option
                  v-for="r in records"
                  :key="r.id"
                  :label="`${r.title} · ${(r.distanceM / 1000).toFixed(2)}km · ${r.startTime?.slice(0, 10)}`"
                  :value="r.id"
                />
              </el-select>
              <el-button type="primary" :loading="posting" @click="handlePost">发布</el-button>
            </div>
          </div>
        </el-card>

        <!-- 筛选 -->
        <div class="feed-bar">
          <el-radio-group v-model="scope" size="small" @change="reloadFeed">
            <el-radio-button value="all">全部动态</el-radio-button>
            <el-radio-button value="follow">关注的人</el-radio-button>
            <el-radio-button value="mine">我的动态</el-radio-button>
          </el-radio-group>
          <el-button size="small" @click="reloadFeed">刷新</el-button>
        </div>

        <div v-loading="loading">
          <el-card v-for="post in posts" :key="post.id" shadow="never" class="post-card">
            <div class="post-head">
              <el-avatar :size="34" :src="post.avatar || undefined" class="avatar"><el-icon><UserFilled /></el-icon></el-avatar>
              <div class="who">
                <div class="name">
                  {{ post.nickname || "跑友" }}
                  <el-tag v-if="post.mine" size="small" type="info">我</el-tag>
                </div>
                <div class="time">{{ post.createTime }}</div>
              </div>
              <div class="spacer"></div>
              <el-button v-if="post.mine" link type="danger" size="small" @click="handleDeletePost(post)">删除</el-button>
            </div>

            <div class="post-content">{{ post.content }}</div>

            <!-- 关联跑步记录 -->
            <div v-if="post.record" class="record-box">
              <div class="rb-main">
                <span class="rb-title">{{ post.record.title }}</span>
                <span class="rb-time">{{ post.record.startTime }}</span>
              </div>
              <div class="rb-kpis">
                <div><b>{{ (post.record.distanceM / 1000).toFixed(2) }}</b><small>km</small></div>
                <div><b>{{ fmtDuration(post.record.durationS) }}</b><small>用时</small></div>
                <div><b>{{ fmtPace(post.record.avgPace) }}</b><small>配速</small></div>
                <div><b>{{ post.record.avgHr ?? "-" }}</b><small>均心率</small></div>
                <div v-if="post.record.trimp"><b>{{ post.record.trimp }}</b><small>TRIMP</small></div>
              </div>
              <el-button link type="primary" size="small" @click="goDetail(post.record.id)">查看轨迹分析 →</el-button>
            </div>

            <div class="post-actions">
              <el-button link :type="post.liked ? 'danger' : 'default'" @click="handleLike(post)">
                {{ post.liked ? "已赞" : "点赞" }} {{ post.likeCount || "" }}
              </el-button>
              <el-button link @click="toggleComments(post)">
                评论 {{ post.commentCount || "" }}
              </el-button>
            </div>

            <div v-if="expandedId === post.id" class="comments">
              <div v-for="c in post.comments" :key="c.id" class="comment">
                <span class="c-name">{{ c.nickname || "跑友" }}：</span>
                <span class="c-text">{{ c.content }}</span>
                <span class="c-time">{{ c.createTime }}</span>
              </div>
              <div v-if="!post.comments.length" class="no-comment">还没有评论，来说两句</div>
              <div class="comment-input">
                <el-input
                  v-model="commentText"
                  size="small"
                  maxlength="200"
                  placeholder="写评论…"
                  @keyup.enter="handleComment(post)"
                />
                <el-button size="small" type="primary" :loading="commenting" @click="handleComment(post)">发送</el-button>
              </div>
            </div>
          </el-card>

          <el-empty v-if="!loading && !posts.length" description="还没有动态，发一条试试" />

          <div v-if="total > posts.length" class="more">
            <el-button :loading="loading" @click="loadMore">加载更多</el-button>
          </div>
        </div>
      </el-col>

      <!-- 右侧跑友榜 -->
      <el-col :xs="24" :md="8">
        <el-card shadow="never">
          <template #header>
            <div class="rank-head">
              <span>跑友榜 · 本周跑量</span>
              <el-button link type="primary" size="small" @click="fetchRunners">刷新</el-button>
            </div>
          </template>
          <div v-loading="runnerLoading">
            <div v-for="(r, i) in runners" :key="r.userId" class="runner">
              <div class="rank-no" :class="{ top: i < 3 }">{{ i + 1 }}</div>
              <el-avatar :size="28" :src="r.avatar || undefined" class="avatar sm"><el-icon><UserFilled /></el-icon></el-avatar>
              <div class="r-info">
                <div class="r-name">
                  {{ r.nickname || "跑友" }}
                  <el-tag v-if="r.mine" size="small" type="info">我</el-tag>
                </div>
                <div class="r-sub">{{ r.weekKm }} km / {{ r.weekRuns }} 次 · 累计 {{ r.totalKm }} km</div>
              </div>
              <el-button
                v-if="!r.mine"
                size="small"
                :type="r.following ? 'default' : 'primary'"
                plain
                @click="handleFollow(r)"
              >
                {{ r.following ? "已关注" : "关注" }}
              </el-button>
            </div>
            <el-empty v-if="!runnerLoading && !runners.length" description="暂无跑友数据" :image-size="60" />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage, ElMessageBox } from "element-plus";
import { UserFilled } from "@element-plus/icons-vue";
import RunAPI from "@/api/run";
import type { RunRecordItem, Runner, SocialPost } from "@/api/run/types";

const router = useRouter();
const loading = ref(false);
const runnerLoading = ref(false);
const posting = ref(false);
const commenting = ref(false);
const scope = ref("all");
const posts = ref<SocialPost[]>([]);
const runners = ref<Runner[]>([]);
const records = ref<RunRecordItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const expandedId = ref<string | null>(null);
const commentText = ref("");
const postContent = ref("");
const postRecordId = ref<string | undefined>(undefined);

function fmtDuration(sec: number) {
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = sec % 60;
  const pad = (n: number) => String(n).padStart(2, "0");
  return h > 0 ? `${h}:${pad(m)}:${pad(s)}` : `${m}:${pad(s)}`;
}

function fmtPace(sec: number | null) {
  if (!sec) return "-";
  return `${Math.floor(sec / 60)}'${String(sec % 60).padStart(2, "0")}"`;
}

async function fetchFeed(reset = true) {
  loading.value = true;
  try {
    if (reset) pageNum.value = 1;
    const page = await RunAPI.getFeed({ pageNum: pageNum.value, pageSize: 10, scope: scope.value });
    total.value = page.total;
    posts.value = reset ? page.list : [...posts.value, ...page.list];
  } finally {
    loading.value = false;
  }
}

function reloadFeed() {
  expandedId.value = null;
  fetchFeed(true);
}

function loadMore() {
  pageNum.value += 1;
  fetchFeed(false);
}

async function fetchRunners() {
  runnerLoading.value = true;
  try {
    runners.value = await RunAPI.getRunners();
  } finally {
    runnerLoading.value = false;
  }
}

async function fetchRecords() {
  const page = await RunAPI.getPage({ pageNum: 1, pageSize: 20 });
  records.value = page.list;
}

async function handlePost() {
  if (!postContent.value.trim()) {
    ElMessage.warning("写点什么再发布吧");
    return;
  }
  posting.value = true;
  try {
    await RunAPI.createPost({ content: postContent.value.trim(), recordId: postRecordId.value ?? null });
    postContent.value = "";
    postRecordId.value = undefined;
    ElMessage.success("已发布");
    reloadFeed();
  } finally {
    posting.value = false;
  }
}

async function handleDeletePost(post: SocialPost) {
  await ElMessageBox.confirm("确定删除这条动态？", "提示", { type: "warning" });
  await RunAPI.deletePost(post.id);
  ElMessage.success("已删除");
  reloadFeed();
}

async function handleLike(post: SocialPost) {
  const res = await RunAPI.toggleLike(post.id);
  post.liked = res.liked;
  post.likeCount = res.likeCount;
}

async function toggleComments(post: SocialPost) {
  if (expandedId.value === post.id) {
    expandedId.value = null;
    return;
  }
  expandedId.value = post.id;
  post.comments = await RunAPI.getComments(post.id);
  commentText.value = "";
}

async function handleComment(post: SocialPost) {
  if (!commentText.value.trim()) return;
  commenting.value = true;
  try {
    await RunAPI.addComment(post.id, commentText.value.trim());
    commentText.value = "";
    post.comments = await RunAPI.getComments(post.id);
    post.commentCount = post.comments.length;
  } finally {
    commenting.value = false;
  }
}

async function handleFollow(r: Runner) {
  const res = await RunAPI.toggleFollow(r.userId);
  r.following = res.following;
  ElMessage.success(r.following ? "已关注" : "已取消关注");
}

function goDetail(id: string) {
  router.push(`/run/record/${id}`);
}

onMounted(() => {
  fetchFeed(true);
  fetchRunners();
  fetchRecords();
});
</script>

<style scoped lang="scss">
.publish-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 10px;
}
.feed-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.post-card {
  margin-bottom: 12px;
}
.post-head {
  display: flex;
  align-items: center;
  gap: 10px;
  .avatar {
    width: 34px;
    height: 34px;
    border-radius: 50%;
    background: var(--el-color-primary-light-7);
    color: var(--el-color-primary);
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 600;
    &.sm {
      width: 28px;
      height: 28px;
      font-size: 12px;
    }
  }
  .name {
    font-weight: 600;
    font-size: 14px;
  }
  .time {
    font-size: 12px;
    opacity: 0.6;
  }
  .spacer {
    flex: 1;
  }
}
.post-content {
  margin: 10px 0;
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
}
.record-box {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  padding: 10px 12px;
  background: var(--el-fill-color-lighter);
  .rb-main {
    display: flex;
    justify-content: space-between;
    font-size: 13px;
    margin-bottom: 8px;
    .rb-title {
      font-weight: 600;
    }
    .rb-time {
      opacity: 0.6;
    }
  }
  .rb-kpis {
    display: flex;
    flex-wrap: wrap;
    gap: 18px;
    font-size: 13px;
    margin-bottom: 6px;
    b {
      font-size: 15px;
      margin-right: 2px;
    }
    small {
      opacity: 0.6;
    }
  }
}
.post-actions {
  margin-top: 8px;
  display: flex;
  gap: 12px;
}
.comments {
  margin-top: 10px;
  border-top: 1px dashed var(--el-border-color-lighter);
  padding-top: 10px;
  .comment {
    font-size: 13px;
    line-height: 1.8;
    .c-name {
      font-weight: 600;
    }
    .c-time {
      font-size: 11px;
      opacity: 0.5;
      margin-left: 8px;
    }
  }
  .no-comment {
    font-size: 12px;
    opacity: 0.55;
    margin-bottom: 6px;
  }
  .comment-input {
    display: flex;
    gap: 8px;
    margin-top: 8px;
  }
}
.more {
  text-align: center;
  margin: 8px 0 16px;
}
.rank-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.runner {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
  &:last-child {
    border-bottom: none;
  }
  .rank-no {
    width: 20px;
    text-align: center;
    font-size: 13px;
    font-weight: 700;
    opacity: 0.6;
    &.top {
      opacity: 1;
      color: var(--el-color-primary);
    }
  }
  .r-info {
    flex: 1;
    min-width: 0;
    .r-name {
      font-size: 13px;
      font-weight: 600;
    }
    .r-sub {
      font-size: 11px;
      opacity: 0.65;
    }
  }
}
.mb12 {
  margin-bottom: 12px;
}
</style>
