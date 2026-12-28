import request from "@/utils/request";
import type { PageResult } from "@/api/common";
import type {
  RunImportResult,
  RunRecordDetail,
  RunRecordItem,
  RunRecordQuery,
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
};

export default RunAPI;
