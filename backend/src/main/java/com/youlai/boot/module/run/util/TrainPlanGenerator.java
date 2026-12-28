package com.youlai.boot.module.run.util;

import com.youlai.boot.module.run.model.entity.TrainPlan;
import com.youlai.boot.module.run.model.entity.TrainPlanItem;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 周期化训练计划生成器
 *
 * 周期划分: 基础期 → 强化期 → 巅峰期 → 减量期（最后 1 周）
 * 周内模板: 周一休息、周二轻松跑、周三质量课、周四轻松跑/休息、周五节奏跑、周六休息、周日长距离
 */
public class TrainPlanGenerator {

    public static final String BASE = "BASE";
    public static final String BUILD = "BUILD";
    public static final String PEAK = "PEAK";
    public static final String TAPER = "TAPER";

    private static final String[] DAY_LABELS = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private static final String[] TPL_BASE = {"REST", "EASY", "REST", "EASY", "REST", "STRENGTH", "LSD"};
    private static final String[] TPL_BUILD = {"REST", "EASY", "INTERVAL", "REST", "EASY", "REST", "LSD"};
    private static final String[] TPL_PEAK = {"REST", "EASY", "INTERVAL", "EASY", "REST", "TEMPO", "LSD"};
    private static final String[] TPL_TAPER = {"REST", "EASY", "REST", "TEMPO", "REST", "REST", "LSD"};

    public static String phaseOf(int week, int totalWeeks) {
        if (week >= totalWeeks) {
            return TAPER;
        }
        int remaining = totalWeeks - 1;
        int base = (int) Math.round(remaining * 0.45);
        int build = (int) Math.round(remaining * 0.35);
        if (week <= base) {
            return BASE;
        }
        if (week <= base + build) {
            return BUILD;
        }
        return PEAK;
    }

    public static String phaseLabel(String phase) {
        switch (phase) {
            case BASE:
                return "基础期";
            case BUILD:
                return "强化期";
            case PEAK:
                return "巅峰期";
            default:
                return "减量期";
        }
    }

    private static double factorOf(String phase) {
        switch (phase) {
            case BASE:
                return 0.85;
            case BUILD:
                return 1.0;
            case PEAK:
                return 1.15;
            default:
                return 0.55;
        }
    }

    private static String[] templateOf(String phase) {
        switch (phase) {
            case BASE:
                return TPL_BASE;
            case BUILD:
                return TPL_BUILD;
            case PEAK:
                return TPL_PEAK;
            default:
                return TPL_TAPER;
        }
    }

    /** 基础距离(公里): [EASY, INTERVAL, TEMPO, LSD] */
    private static double[] baseDist(String goal) {
        switch (goal) {
            case "5K":
                return new double[]{5, 6, 6, 8};
            case "HM":
                return new double[]{8, 10, 10, 18};
            case "FM":
                return new double[]{10, 12, 12, 30};
            default:
                return new double[]{6, 8, 8, 12};
        }
    }

    /** 目标配速(秒/公里) */
    private static int targetPace(String goal) {
        switch (goal) {
            case "5K":
                return 300;
            case "HM":
                return 340;
            case "FM":
                return 360;
            default:
                return 320;
        }
    }

    public static String goalLabel(String goal) {
        switch (goal == null ? "" : goal) {
            case "5K":
                return "5 公里";
            case "HM":
                return "半程马拉松";
            case "FM":
                return "全程马拉松";
            default:
                return "10 公里";
        }
    }

    public static String itemLabel(String type) {
        switch (type) {
            case "EASY":
                return "轻松跑";
            case "TEMPO":
                return "节奏跑";
            case "INTERVAL":
                return "间歇跑";
            case "LSD":
                return "长距离";
            case "STRENGTH":
                return "力量训练";
            default:
                return "休息";
        }
    }

    private static String noteOf(String type, String goal) {
        switch (type) {
            case "EASY":
                return "轻松有氧，全程能说完整句子";
            case "INTERVAL":
                return "热身2km → 6×400m 快跑（走/慢跑200m 恢复）→ 放松1km";
            case "TEMPO":
                return "热身1km，节奏配速连续跑，结束放松1km";
            case "LSD":
                return "长距离慢跑，心率控制在 Z2，注意补水与能量补给";
            case "STRENGTH":
                return "核心 + 臀腿 + 拉伸 30 分钟";
            default:
                return "完全休息或散步拉伸";
        }
    }

    private static int[] paceRange(String type, int targetPace) {
        switch (type) {
            case "EASY":
                return new int[]{targetPace + 45, targetPace + 75};
            case "LSD":
                return new int[]{targetPace + 50, targetPace + 90};
            case "TEMPO":
                return new int[]{targetPace - 5, targetPace + 15};
            case "INTERVAL":
                return new int[]{targetPace - 30, targetPace - 5};
            default:
                return null;
        }
    }

    public static List<TrainPlanItem> generate(TrainPlan plan) {
        int weeks = plan.getWeeks() == null ? 8 : Math.max(2, Math.min(24, plan.getWeeks()));
        String goal = plan.getGoalType() == null ? "10K" : plan.getGoalType().toUpperCase();
        double[] base = baseDist(goal);
        int targetPace = targetPace(goal);
        LocalDate start = plan.getStartDate();

        List<TrainPlanItem> items = new ArrayList<>();
        for (int w = 1; w <= weeks; w++) {
            String phase = phaseOf(w, weeks);
            double factor = factorOf(phase);
            String[] tpl = templateOf(phase);
            for (int d = 1; d <= 7; d++) {
                String type = tpl[d - 1];
                TrainPlanItem it = new TrainPlanItem();
                it.setPlanId(plan.getId());
                it.setUserId(plan.getUserId());
                it.setWeekIndex(w);
                it.setDayOfWeek(d);
                it.setPlanDate(start.plusDays((long) (w - 1) * 7 + (d - 1)));
                it.setItemType(type);
                it.setNote(noteOf(type, goal));
                it.setStatus(0);
                if (!"REST".equals(type) && !"STRENGTH".equals(type)) {
                    double km;
                    if ("EASY".equals(type)) {
                        km = base[0] * factor;
                    } else if ("INTERVAL".equals(type)) {
                        km = base[1] * factor;
                    } else if ("TEMPO".equals(type)) {
                        km = base[2] * factor;
                    } else {
                        km = base[3] * factor;
                    }
                    int meters = (int) Math.round(km * 1000 / 500.0) * 500;
                    it.setTargetDistanceM(meters);
                    int[] pace = paceRange(type, targetPace);
                    if (pace != null) {
                        it.setTargetPaceMin(pace[0]);
                        it.setTargetPaceMax(pace[1]);
                        int avgPace = (pace[0] + pace[1]) / 2;
                        it.setTargetDurationS((int) Math.round(meters / 1000.0 * avgPace));
                    }
                } else if ("STRENGTH".equals(type)) {
                    it.setTargetDurationS(1800);
                }
                items.add(it);
            }
        }
        return items;
    }

    public static String dayLabel(int dayOfWeek) {
        return DAY_LABELS[Math.max(1, Math.min(7, dayOfWeek)) - 1];
    }
}
