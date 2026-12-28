import request from "@/utils/request";
import type { PageResult } from "@/api/common";
import type {
  AppleHealthImportResult,
  RunImportResult,
  RunLoad,
  RunProfile,
  RunProfileForm,
  RunRecordDetail,
  RunRecordItem,
  RunRecordQuery,
  Runner,
  SocialComment,
  SocialPost,
  TrainPlan,
  TrainPlanDetail,
  TrainPlanForm,
  TrainPlanItem,
} from "./types";

const RUN_BASE_URL = "/api/v1/run";

const RunAPI = {
  /** 跑步记录分页 */
  getPage(queryParams: RunRecordQuery) {
    return request<PageResult<RunRecordItem>>({
      url: `${RUN_BASE_URL}/records`,
      method: "get",
      params: queryParams,
    });
  },

  /** 跑步记录详情（含轨迹点与公里分段） */
  getDetail(id: string) {
    return request<RunRecordDetail>({
      url: `${RUN_BASE_URL}/records/${id}`,
      method: "get",
    });
  },

  /** 删除跑步记录 */
  deleteRecord(id: string) {
    return request<boolean>({
      url: `${RUN_BASE_URL}/records/${id}`,
      method: "delete",
    });
  },

  /** 导入 GPX 轨迹文件 */
  importGpx(file: File) {
    const formData = new FormData();
    formData.append("file", file);
    return request<RunImportResult>({
      url: `${RUN_BASE_URL}/import/gpx`,
      method: "post",
      data: formData,
      headers: { "Content-Type": "multipart/form-data" },
    });
  },

  /** 导入 Apple 健康导出包 export.zip（解析最近 limit 次跑步） */
  importAppleHealth(file: File, limit = 20) {
    const formData = new FormData();
    formData.append("file", file);
    return request<AppleHealthImportResult>({
      url: `${RUN_BASE_URL}/import/apple-health`,
      method: "post",
      params: { limit },
      data: formData,
      headers: { "Content-Type": "multipart/form-data" },
    });
  },

  // ---------------- 跑者画像 ----------------

  getProfile() {
    return request<RunProfile>({
      url: `${RUN_BASE_URL}/profile`,
      method: "get",
    });
  },

  saveProfile(data: RunProfileForm) {
    return request<RunProfile>({
      url: `${RUN_BASE_URL}/profile`,
      method: "put",
      data,
    });
  },

  // ---------------- 训练负荷 ----------------

  getLoad(days = 90) {
    return request<RunLoad>({
      url: `${RUN_BASE_URL}/load`,
      method: "get",
      params: { days },
    });
  },

  // ---------------- 训练计划 ----------------

  getPlans() {
    return request<TrainPlan[]>({
      url: `${RUN_BASE_URL}/plans`,
      method: "get",
    });
  },

  getPlanDetail(id: string) {
    return request<TrainPlanDetail>({
      url: `${RUN_BASE_URL}/plans/${id}`,
      method: "get",
    });
  },

  createPlan(data: TrainPlanForm) {
    return request<TrainPlanDetail>({
      url: `${RUN_BASE_URL}/plans`,
      method: "post",
      data,
    });
  },

  updatePlan(id: string, data: Partial<TrainPlanForm> & { status?: number }) {
    return request<TrainPlanDetail>({
      url: `${RUN_BASE_URL}/plans/${id}`,
      method: "put",
      data,
    });
  },

  deletePlan(id: string) {
    return request<void>({
      url: `${RUN_BASE_URL}/plans/${id}`,
      method: "delete",
    });
  },

  startPlan(id: string) {
    return request<TrainPlanDetail>({
      url: `${RUN_BASE_URL}/plans/${id}/start`,
      method: "post",
    });
  },

  updatePlanItem(itemId: string, status: number) {
    return request<TrainPlanItem>({
      url: `${RUN_BASE_URL}/plans/items/${itemId}`,
      method: "put",
      params: { status },
    });
  },

  autoMatchPlan(id: string) {
    return request<number>({
      url: `${RUN_BASE_URL}/plans/${id}/auto-match`,
      method: "post",
    });
  },

  // ---------------- 跑友社交 ----------------

  getFeed(params: { pageNum: number; pageSize: number; scope?: string }) {
    return request<PageResult<SocialPost>>({
      url: `${RUN_BASE_URL}/social/feed`,
      method: "get",
      params,
    });
  },

  createPost(data: { content: string; recordId?: string | null }) {
    return request<SocialPost>({
      url: `${RUN_BASE_URL}/social/posts`,
      method: "post",
      data,
    });
  },

  deletePost(id: string) {
    return request<void>({
      url: `${RUN_BASE_URL}/social/posts/${id}`,
      method: "delete",
    });
  },

  toggleLike(id: string) {
    return request<{ liked: boolean; likeCount: number }>({
      url: `${RUN_BASE_URL}/social/posts/${id}/like`,
      method: "post",
    });
  },

  getComments(id: string) {
    return request<SocialComment[]>({
      url: `${RUN_BASE_URL}/social/posts/${id}/comments`,
      method: "get",
    });
  },

  addComment(id: string, content: string) {
    return request<SocialComment>({
      url: `${RUN_BASE_URL}/social/posts/${id}/comments`,
      method: "post",
      data: { content },
    });
  },

  getRunners() {
    return request<Runner[]>({
      url: `${RUN_BASE_URL}/social/runners`,
      method: "get",
    });
  },

  toggleFollow(userId: string) {
    return request<{ following: boolean }>({
      url: `${RUN_BASE_URL}/social/runners/${userId}/follow`,
      method: "post",
    });
  },
};

export default RunAPI;
