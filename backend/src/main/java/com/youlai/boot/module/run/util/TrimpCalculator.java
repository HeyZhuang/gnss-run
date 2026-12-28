package com.youlai.boot.module.run.util;

/**
 * 训练负荷计算（Banister TRIMP）
 *
 * TRIMP = 时长(min) × HRr × a × e^(b × HRr)
 * 男: a=0.64, b=1.92 ； 女: a=0.86, b=1.67
 * HRr = (平均心率 - 静息心率) / (最大心率 - 静息心率)
 */
public class TrimpCalculator {

    /** 无心率数据时的默认强度（约 70% HRR，Z3） */
    private static final double DEFAULT_HRR = 0.7;

    public static double trimp(Integer durationS, Integer avgHr, int maxHr, int restHr, Integer gender) {
        if (durationS == null || durationS <= 0) {
            return 0;
        }
        double minutes = durationS / 60.0;
        double hrr;
        if (avgHr != null && avgHr > 0) {
            hrr = (avgHr - restHr) / (double) Math.max(1, maxHr - restHr);
        } else {
            hrr = DEFAULT_HRR;
        }
        // 限制在 Z1~Z5 区间内
        if (hrr < 0.5) {
            hrr = 0.5;
        }
        if (hrr > 1.0) {
            hrr = 1.0;
        }
        double factor = (gender != null && gender == 2)
                ? 0.86 * Math.exp(1.67 * hrr)
                : 0.64 * Math.exp(1.92 * hrr);
        return minutes * hrr * factor;
    }

    public static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
