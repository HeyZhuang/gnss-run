/** 跑步记录列表项 */
export interface RunRecordItem {
  id: string;
  source: string;
  title: string;
  startTime: string;
  endTime: string;
  durationS: number;
  distanceM: number;
  avgHr: number | null;
  maxHr: number | null;
  calories: number | null;
  elevationGain: number | null;
  hasGps: number;
  avgPace: number | null;
}

/** 公里分段 */
export interface RunSplitItem {
  kmIndex: number;
  distanceM: number;
  durationS: number;
  paceSPerKm: number | null;
  avgHr: number | null;
  maxHr: number | null;
  hrZone: number | null;
  elevationGain: number | null;
  paceLevel: number;
}

/** 轨迹采样点 */
export interface RunPointItem {
  seq: number;
  ts: string;
  lat: number;
  lng: number;
  ele: number | null;
  hr: number | null;
  speed: number | null;
  cadence: number | null;
}

/** 跑步记录详情 */
export interface RunRecordDetail {
  record: RunRecordItem;
  points: RunPointItem[];
  splits: RunSplitItem[];
  zoneSeconds: Record<string, number>;
  maxHrSetting: number;
  restingHrSetting: number;
}

/** 导入结果 */
export interface RunImportResult {
  recordId: string;
  distanceM: number;
  durationS: number;
  avgPace: number | null;
  avgHr: number | null;
  maxHr: number | null;
  pointCount: number;
  splitCount: number;
  costMs: string;
  message: string;
}

/** 分页查询参数 */
export interface RunRecordQuery {
  pageNum: number;
  pageSize: number;
  startDate?: string;
  endDate?: string;
  source?: string;
}
