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
  /** 训练负荷 TRIMP */
  trimp?: number | null;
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
export interface AppleHealthImportResult {
  total: number;
  imported: number;
  skipped: number;
  failed: number;
  withGps: number;
  message: string;
  records: RunImportResult[];
}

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

/** 心率区间 */
export interface HrZone {
  zone: number;
  name: string;
  minHr: number;
  maxHr: number;
  desc: string;
}

/** 跑者画像 */
export interface RunProfile {
  userId: string;
  nickname: string;
  avatar: string | null;
  gender: number | null;
  birthDate: string | null;
  heightCm: number | null;
  weightKg: number | null;
  maxHr: number | null;
  restingHr: number | null;
  weeklyGoalKm: number | null;
  age: number | null;
  hrMaxEstimated: number | null;
  maxHrEffective: number;
  restingHrEffective: number;
  bmi: number | null;
  weeklyKm: number;
  weeklyRuns: number;
  weeklyGoalPercent: number | null;
  totalKm: number;
  totalRuns: number;
  zones: HrZone[];
}

/** 画像表单 */
export interface RunProfileForm {
  gender: number;
  birthDate?: string | null;
  heightCm?: number | null;
  weightKg?: number | null;
  maxHr?: number | null;
  restingHr?: number | null;
  weeklyGoalKm?: number | null;
}

/** 训练负荷曲线点 */
export interface LoadPoint {
  date: string;
  trimp: number;
  ctl: number;
  atl: number;
  tsb: number;
}

/** 训练负荷 */
export interface RunLoad {
  series: LoadPoint[];
  ctl: number;
  atl: number;
  tsb: number;
  status: string;
  statusText: string;
  advice: string;
  days: number;
  weeklyTrimp: number;
  prevWeekTrimp: number;
  weeklyChange: number | null;
  sessions: number;
  avgTrimp: number;
  maxTrimp: number;
}

/** 训练计划 */
export interface TrainPlan {
  id: string;
  name: string;
  goalType: string;
  goalLabel: string;
  startDate: string;
  endDate: string;
  weeks: number;
  status: number;
  statusLabel: string;
  totalDistanceKm: number | null;
  description: string | null;
  totalItems: number;
  runItems: number;
  doneItems: number;
  skippedItems: number;
  progress: number;
  currentWeek: number;
}

/** 训练计划条目 */
export interface TrainPlanItem {
  id: string;
  weekIndex: number;
  dayOfWeek: number;
  dayLabel: string;
  planDate: string;
  itemType: string;
  itemLabel: string;
  targetDistanceM: number | null;
  targetDurationS: number | null;
  targetPaceMin: number | null;
  targetPaceMax: number | null;
  paceRange: string | null;
  note: string | null;
  status: number;
  matchedRecordId: string | null;
  matchScore: number | null;
}

/** 周摘要 */
export interface WeekSummary {
  weekIndex: number;
  phase: string;
  phaseLabel: string;
  dateRange: string;
  totalKm: number;
  runItems: number;
  doneItems: number;
  skippedItems: number;
}

/** 训练计划详情 */
export interface TrainPlanDetail {
  plan: TrainPlan;
  items: TrainPlanItem[];
  weeks: WeekSummary[];
}

/** 训练计划表单 */
export interface TrainPlanForm {
  name?: string;
  goalType: string;
  weeks: number;
  startDate: string;
  description?: string;
}

/** 社交动态 */
export interface SocialPost {
  id: string;
  userId: string;
  nickname: string | null;
  avatar: string | null;
  content: string;
  recordId: string | null;
  likeCount: number;
  commentCount: number;
  liked: boolean;
  mine: boolean;
  createTime: string;
  record: RunRecordItem | null;
  comments: SocialComment[];
}

/** 动态评论 */
export interface SocialComment {
  id: string;
  postId: string;
  userId: string;
  nickname: string | null;
  avatar: string | null;
  content: string;
  mine: boolean;
  createTime: string;
}

/** 跑友 */
export interface Runner {
  userId: string;
  nickname: string | null;
  avatar: string | null;
  weekKm: number;
  weekRuns: number;
  totalKm: number;
  totalRuns: number;
  following: boolean;
  mine: boolean;
}
