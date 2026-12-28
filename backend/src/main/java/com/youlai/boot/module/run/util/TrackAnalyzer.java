package com.youlai.boot.module.run.util;

import com.youlai.boot.module.run.model.entity.RunPoint;
import com.youlai.boot.module.run.model.entity.RunSplit;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 轨迹分析器
 *
 * <p>处理链：时间戳补全 → 速度门限清洗（剔除 GNSS 漂移点）→ 卡尔曼平滑（常速度模型）
 * → 里程积分 → 公里分段（配速 / 心率）→ 心率区间分布（Karvonen 储备心率法）</p>
 */
public class TrackAnalyzer {

    /** 速度门限：超过 12 m/s（43.2 km/h）视为漂移点 */
    public static final double MAX_SPEED_MPS = 12.0;

    /** 静止漂移阈值：小于 0.3 m 的位移不计入里程 */
    public static final double MIN_MOVE_M = 0.3;

    private static final double EARTH_R = 6371000.0;

    private static final int DEFAULT_MAX_HR = 190;
    private static final int DEFAULT_REST_HR = 60;

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private TrackAnalyzer() {
    }

    public static AnalyzeResult analyze(List<RawPoint> raw, Integer maxHrCfg, Integer restingHrCfg) {
        if (raw == null || raw.isEmpty()) {
            throw new IllegalArgumentException("轨迹点为空");
        }
        int maxHr = maxHrCfg != null && maxHrCfg > 0 ? maxHrCfg : DEFAULT_MAX_HR;
        int restHr = restingHrCfg != null && restingHrCfg > 0 ? restingHrCfg : DEFAULT_REST_HR;

        // ---------- 0. 时间戳补全（缺失时按 1Hz 递推） ----------
        long baseTs = raw.get(0).getTs() != null ? raw.get(0).getTs() : System.currentTimeMillis();
        long prevTs = baseTs;
        for (RawPoint p : raw) {
            if (p.getTs() == null || p.getTs() <= 0) {
                p.setTs(prevTs + 1000L);
            }
            prevTs = p.getTs();
        }

        // ---------- 1. 清洗：速度门限剔除漂移点 ----------
        List<RawPoint> cleaned = new ArrayList<>(raw.size());
        cleaned.add(raw.get(0));
        int dropped = 0;
        RawPoint last = raw.get(0);
        for (int i = 1; i < raw.size(); i++) {
            RawPoint p = raw.get(i);
            double dt = (p.getTs() - last.getTs()) / 1000.0;
            if (dt <= 0) {
                // 时间倒流/重复，跳过
                dropped++;
                continue;
            }
            double d = haversine(last.getLat(), last.getLng(), p.getLat(), p.getLng());
            if (d / dt > MAX_SPEED_MPS) {
                dropped++;
                continue;
            }
            cleaned.add(p);
            last = p;
        }

        // ---------- 2. 卡尔曼平滑（经纬度各一路，常速度模型） ----------
        int n = cleaned.size();
        double[] lat = new double[n];
        double[] lng = new double[n];
        Kalman1D kLat = new Kalman1D(cleaned.get(0).getLat());
        Kalman1D kLng = new Kalman1D(cleaned.get(0).getLng());
        lat[0] = cleaned.get(0).getLat();
        lng[0] = cleaned.get(0).getLng();
        for (int i = 1; i < n; i++) {
            double dt = Math.max(0.2, Math.min(10.0, (cleaned.get(i).getTs() - cleaned.get(i - 1).getTs()) / 1000.0));
            lat[i] = kLat.update(cleaned.get(i).getLat(), dt);
            lng[i] = kLng.update(cleaned.get(i).getLng(), dt);
        }

        // ---------- 3. 里程积分 ----------
        long[] ts = new long[n];
        double[] cum = new double[n];
        for (int i = 0; i < n; i++) {
            ts[i] = cleaned.get(i).getTs();
            if (i == 0) {
                cum[i] = 0;
                continue;
            }
            double d = haversine(lat[i - 1], lng[i - 1], lat[i], lng[i]);
            if (d < MIN_MOVE_M) {
                d = 0;
            }
            cum[i] = cum[i - 1] + d;
        }
        double totalDist = cum[n - 1];
        int durationS = (int) Math.max(0, (ts[n - 1] - ts[0]) / 1000L);

        // ---------- 4. 公里分段（按里程插值切分） ----------
        List<Long> boundaries = new ArrayList<>();
        int km = 1;
        for (int i = 1; i < n && km * 1000.0 <= totalDist; i++) {
            while (km * 1000.0 <= cum[i] && km * 1000.0 > cum[i - 1]) {
                double segD = cum[i] - cum[i - 1];
                double frac = segD > 0 ? (km * 1000.0 - cum[i - 1]) / segD : 1.0;
                boundaries.add(ts[i - 1] + (long) ((ts[i] - ts[i - 1]) * frac));
                km++;
            }
        }

        // ---------- 5. 分段统计（心率 / 爬升 / 心率区间） ----------
        List<RunSplit> splits = new ArrayList<>();
        int fullKm = (int) Math.floor(totalDist / 1000.0);
        long startTs = ts[0];
        double splitStartCum = 0;
        int kmIndex = 1;
        for (Long b : boundaries) {
            double dist = Math.min(1000.0, totalDist - splitStartCum);
            int dur = (int) Math.max(0, (b - startTs) / 1000L);
            splits.add(buildSplit(kmIndex, dist, dur, startTs, b, cum, ts, lat, lng, cleaned, maxHr, restHr, splitStartCum));
            startTs = b;
            splitStartCum = kmIndex * 1000.0;
            kmIndex++;
        }
        // 收尾：不足 1 公里的尾段（>=100m 才记录）
        double tailDist = totalDist - splitStartCum;
        if (tailDist >= 100) {
            int dur = (int) Math.max(0, (ts[n - 1] - startTs) / 1000L);
            splits.add(buildSplit(kmIndex, tailDist, dur, startTs, ts[n - 1], cum, ts, lat, lng, cleaned, maxHr, restHr, splitStartCum));
        }

        // ---------- 6. 心率区间时长 & 总体指标 ----------
        Map<Integer, Integer> zoneSeconds = new LinkedHashMap<>();
        for (int z = 1; z <= 5; z++) {
            zoneSeconds.put(z, 0);
        }
        double hrSum = 0;
        int hrCount = 0;
        int hrMax = 0;
        for (int i = 0; i < n; i++) {
            Integer hr = cleaned.get(i).getHr();
            if (hr == null || hr <= 0) {
                continue;
            }
            hrSum += hr;
            hrCount++;
            hrMax = Math.max(hrMax, hr);
            double dt = i == 0 ? 0 : (ts[i] - ts[i - 1]) / 1000.0;
            int z = zoneOf(hr, maxHr, restHr);
            zoneSeconds.merge(z, (int) Math.round(dt), Integer::sum);
        }

        // ---------- 7. 组装轨迹点 ----------
        List<RunPoint> points = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            RunPoint p = new RunPoint();
            p.setSeq(i);
            p.setTs(LocalDateTime.ofInstant(Instant.ofEpochMilli(ts[i]), ZONE));
            p.setLat(scale(lat[i], 7));
            p.setLng(scale(lng[i], 7));
            Double ele = cleaned.get(i).getEle();
            p.setEle(ele == null ? null : scale(ele, 2));
            p.setHr(cleaned.get(i).getHr());
            p.setCadence(cleaned.get(i).getCadence());
            double sp = 0;
            if (i > 0) {
                double dt = Math.max(0.001, (ts[i] - ts[i - 1]) / 1000.0);
                sp = (cum[i] - cum[i - 1]) / dt;
            }
            p.setSpeed(scale(sp, 3));
            points.add(p);
        }

        // ---------- 8. 爬升（海拔 5 点滑动平均 + 2m 迟滞门限，抑制气压计噪声） ----------
        double[] eleS = smoothEle(cleaned);
        int eleGain = (int) Math.round(eleGain(eleS, 0, n - 1));

        AnalyzeResult r = new AnalyzeResult();
        r.setDistanceM((int) Math.round(totalDist));
        r.setDurationS(durationS);
        r.setAvgHr(hrCount > 0 ? (int) Math.round(hrSum / hrCount) : null);
        r.setMaxHr(hrMax > 0 ? hrMax : null);
        r.setElevationGain(eleGain);
        r.setPoints(points);
        r.setSplits(splits);
        r.setZoneSeconds(zoneSeconds);
        r.setDroppedPoints(dropped);
        return r;
    }

    /**
     * 构建单个公里分段
     */
    private static RunSplit buildSplit(int kmIndex, double dist, int dur, long tStart, long tEnd,
                                      double[] cum, long[] ts, double[] lat, double[] lng,
                                      List<RawPoint> cleaned, int maxHr, int restHr, double splitStartCum) {
        RunSplit s = new RunSplit();
        s.setKmIndex(kmIndex);
        s.setDistanceM((int) Math.round(dist));
        s.setDurationS(dur);
        s.setPaceSPerKm(dist > 0 ? (int) Math.round(dur / (dist / 1000.0)) : null);

        long hrSum = 0;
        int hrCount = 0;
        int hrMax = 0;
        for (int i = 0; i < cum.length; i++) {
            if (cum[i] < splitStartCum || cum[i] > splitStartCum + dist + 1) {
                continue;
            }
            Integer hr = cleaned.get(i).getHr();
            if (hr != null && hr > 0) {
                hrSum += hr;
                hrCount++;
                hrMax = Math.max(hrMax, hr);
            }
        }
        // 本段爬升：海拔平滑后按 2m 迟滞门限累计正增量
        double[] eleS = smoothEle(cleaned);
        int from = 0;
        int to = cum.length - 1;
        for (int i = 0; i < cum.length; i++) {
            if (cum[i] >= splitStartCum) {
                from = i;
                break;
            }
        }
        for (int i = from; i < cum.length; i++) {
            if (cum[i] > splitStartCum + dist + 1) {
                to = i - 1;
                break;
            }
        }
        int eleGain = (int) Math.round(eleGain(eleS, from, Math.max(from, to)));

        s.setAvgHr(hrCount > 0 ? (int) Math.round((double) hrSum / hrCount) : null);
        s.setMaxHr(hrMax > 0 ? hrMax : null);
        s.setHrZone(hrCount > 0 ? zoneOf((int) Math.round((double) hrSum / hrCount), maxHr, restHr) : null);
        s.setElevationGain(eleGain);
        return s;
    }

    /** 爬升迟滞门限（米）：小于该幅度的起伏视为气压计噪声 */
    private static final double ELE_HYSTERESIS_M = 2.0;

    /**
     * 海拔 5 点滑动平均（缺失/非法值跳过，无海拔时返回 NaN 数组）
     *
     * <p>部分 Apple 导出轨迹的 &lt;ele&gt; 为 0，属无效值，按缺失处理。</p>
     */
    private static double[] smoothEle(List<RawPoint> pts) {
        int n = pts.size();
        double[] out = new double[n];
        java.util.Arrays.fill(out, Double.NaN);
        for (int i = 0; i < n; i++) {
            double sum = 0;
            int cnt = 0;
            for (int j = Math.max(0, i - 2); j <= Math.min(n - 1, i + 2); j++) {
                Double e = validEle(pts.get(j).getEle());
                if (e != null) {
                    sum += e;
                    cnt++;
                }
            }
            if (cnt > 0) {
                out[i] = sum / cnt;
            }
        }
        return out;
    }

    private static Double validEle(Double e) {
        if (e == null || e == 0.0 || e < -500 || e > 9000) {
            return null;
        }
        return e;
    }

    /**
     * 迟滞累计爬升：只有相对基准上升超过门限才计入并抬升基准，下降超过门限则重置基准。
     *
     * <p>直接累加逐点正增量会把气压计/高度计噪声全部算成爬升（实测 1s 采样 5km 可虚增 800m）。</p>
     */
    private static double eleGain(double[] eleS, int from, int to) {
        double gain = 0;
        double ref = Double.NaN;
        for (int i = from; i <= to; i++) {
            double e = eleS[i];
            if (Double.isNaN(e)) {
                continue;
            }
            if (Double.isNaN(ref)) {
                ref = e;
                continue;
            }
            if (e > ref + ELE_HYSTERESIS_M) {
                gain += e - ref;
                ref = e;
            } else if (e < ref - ELE_HYSTERESIS_M) {
                ref = e;
            }
        }
        return gain;
    }

    /**
     * 心率区间（Karvonen 储备心率法）
     *
     * <p>区间划分：&lt;50% HRR 为 Z1，之后每 10% 递增，&gt;=90% 为 Z5</p>
     */
    public static int zoneOf(int hr, int maxHr, int restHr) {
        int hrr = Math.max(1, maxHr - restHr);
        double pct = (hr - restHr) * 100.0 / hrr;
        int z = 1 + (int) Math.floor((pct - 50) / 10.0);
        if (z < 1) {
            z = 1;
        }
        if (z > 5) {
            z = 5;
        }
        return z;
    }

    /**
     * 半正矢公式计算球面距离（米）
     */
    public static double haversine(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_R * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    private static BigDecimal scale(double v, int scale) {
        return new BigDecimal(v).setScale(scale, RoundingMode.HALF_UP);
    }

    /**
     * 一维常速度模型卡尔曼滤波（用于经纬度平滑）
     */
    private static class Kalman1D {
        private double x;
        private double v;
        private double p00 = 1;
        private double p01 = 0;
        private double p11 = 1;

        /** 过程噪声（度²/秒³） */
        private final double q = 1e-10;

        /** 观测噪声（度²，约 3 米标准差） */
        private final double r = 1e-9;

        Kalman1D(double z0) {
            this.x = z0;
            this.v = 0;
        }

        double update(double z, double dt) {
            // 预测
            x = x + v * dt;
            double n00 = p00 + 2 * p01 * dt + p11 * dt * dt + q * dt * dt * dt / 3.0;
            double n01 = p01 + p11 * dt + q * dt * dt / 2.0;
            double n11 = p11 + q * dt;
            p00 = n00;
            p01 = n01;
            p11 = n11;
            // 更新
            double s = p00 + r;
            double k0 = p00 / s;
            double k1 = p01 / s;
            double y = z - x;
            x += k0 * y;
            v += k1 * y;
            p00 = (1 - k0) * p00;
            p01 = (1 - k0) * p01;
            p11 = p11 - k1 * p01;
            return x;
        }
    }
}
