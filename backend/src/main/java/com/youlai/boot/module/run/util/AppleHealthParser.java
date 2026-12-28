package com.youlai.boot.module.run.util;

import lombok.Data;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Apple 健康导出包（export.zip）解析器
 *
 * <p>流式解析 export.xml（可达数百 MB，禁止一次性读入内存），提取：
 * <ul>
 *   <li>跑步 Workout（时长、距离、热量、平均/最大心率）</li>
 *   <li>对应时间窗内的心率 Record 采样</li>
 *   <li>workout-routes/*.gpx 轨迹，按时间窗归属到对应跑步</li>
 * </ul>
 */
public class AppleHealthParser {

    private static final DateTimeFormatter APPLE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss Z");
    /** 心率采样归属某次跑步的容差（毫秒） */
    private static final long HR_MARGIN_MS = 5 * 60 * 1000L;

    private AppleHealthParser() {
    }

    /**
     * 一次跑步记录（Apple Health Workout + 可选轨迹 + 心率采样）
     */
    @Data
    public static class Workout {
        private String uuid;
        private Long startMs;
        private Long endMs;
        private Integer durationS;
        /** 米 */
        private Double distanceM;
        private Integer calories;
        private Integer avgHr;
        private Integer maxHr;
        private Integer avgCadence;
        /** 轨迹点（来自 workout-routes/*.gpx） */
        private List<RawPoint> points = new ArrayList<>();
        /** 心率采样：[时间戳毫秒, bpm] */
        private List<long[]> hrSamples = new ArrayList<>();

        public boolean hasGps() {
            return points != null && points.size() >= 2;
        }
    }

    /**
     * 解析导出包，返回最近 {@code limit} 次跑步（按开始时间倒序）
     */
    public static List<Workout> parse(ZipFile zip, int limit) throws Exception {
        ZipEntry xml = findEntry(zip, "export.xml");
        if (xml == null) {
            throw new IllegalArgumentException("压缩包内未找到 export.xml，请确认是 Apple 健康导出包");
        }
        List<Workout> workouts = parseWorkouts(zip, xml);
        workouts.sort(Comparator.comparingLong((Workout w) -> w.getStartMs() == null ? 0L : w.getStartMs()).reversed());
        if (limit > 0 && workouts.size() > limit) {
            workouts = new ArrayList<>(workouts.subList(0, limit));
        }
        parseHeartRate(zip, xml, workouts);
        attachRoutes(zip, workouts);
        return workouts;
    }

    // ---------------- export.xml 两遍流式解析 ----------------

    private static List<Workout> parseWorkouts(ZipFile zip, ZipEntry entry) throws Exception {
        List<Workout> list = new ArrayList<>();
        XMLInputFactory factory = newFactory();
        try (InputStream in = zip.getInputStream(entry)) {
            XMLStreamReader reader = factory.createXMLStreamReader(in, "UTF-8");
            Workout current = null;
            boolean running = false;
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT) {
                    String name = reader.getLocalName();
                    if ("Workout".equals(name)) {
                        String type = attr(reader, "workoutActivityType");
                        running = type != null && type.toLowerCase().contains("running");
                        if (running) {
                            current = new Workout();
                            current.setUuid(attr(reader, "uuid"));
                            current.setStartMs(parseTimeMs(attr(reader, "startDate")));
                            current.setEndMs(parseTimeMs(attr(reader, "endDate")));
                            current.setDurationS(durationSeconds(attr(reader, "duration"), attr(reader, "durationUnit")));
                            current.setDistanceM(distanceMeters(attr(reader, "totalDistance"), attr(reader, "totalDistanceUnit")));
                            current.setCalories(parseInt(attr(reader, "totalEnergyBurned")));
                        } else {
                            current = null;
                        }
                    } else if ("WorkoutStatistics".equals(name) && current != null) {
                        String type = attr(reader, "type");
                        if (type == null) {
                            continue;
                        }
                        if (type.contains("HeartRate")) {
                            Integer avg = parseInt(attr(reader, "average"));
                            Integer max = parseInt(attr(reader, "maximum"));
                            if (avg != null) {
                                current.setAvgHr(avg);
                            }
                            if (max != null) {
                                current.setMaxHr(max);
                            }
                        } else if (type.contains("DistanceWalkingRunning")) {
                            Double sum = parseDouble(attr(reader, "sum"));
                            if (sum != null && (current.getDistanceM() == null || current.getDistanceM() <= 0)) {
                                current.setDistanceM(distanceMeters(attr(reader, "sum"), attr(reader, "unit")));
                            }
                        }
                    }
                } else if (event == XMLStreamConstants.END_ELEMENT) {
                    String name = reader.getLocalName();
                    if ("Workout".equals(name) && current != null) {
                        if (current.getStartMs() != null && current.getEndMs() != null) {
                            list.add(current);
                        }
                        current = null;
                    }
                }
            }
            reader.close();
        }
        return list;
    }

    private static void parseHeartRate(ZipFile zip, ZipEntry entry, List<Workout> workouts) throws Exception {
        if (workouts.isEmpty()) {
            return;
        }
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;
        for (Workout w : workouts) {
            min = Math.min(min, w.getStartMs() - HR_MARGIN_MS);
            max = Math.max(max, w.getEndMs() + HR_MARGIN_MS);
        }
        XMLInputFactory factory = newFactory();
        int kept = 0;
        try (InputStream in = zip.getInputStream(entry)) {
            XMLStreamReader reader = factory.createXMLStreamReader(in, "UTF-8");
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.START_ELEMENT && "Record".equals(reader.getLocalName())) {
                    String type = attr(reader, "type");
                    if (type == null || !type.equals("HKQuantityTypeIdentifierHeartRate")) {
                        continue;
                    }
                    Long ts = parseTimeMs(attr(reader, "startDate"));
                    Integer bpm = parseInt(attr(reader, "value"));
                    if (ts == null || bpm == null || bpm <= 30 || bpm > 230) {
                        continue;
                    }
                    if (ts < min || ts > max) {
                        continue;
                    }
                    for (Workout w : workouts) {
                        if (ts >= w.getStartMs() - HR_MARGIN_MS && ts <= w.getEndMs() + HR_MARGIN_MS) {
                            w.getHrSamples().add(new long[]{ts, bpm});
                            kept++;
                            break;
                        }
                    }
                }
            }
            reader.close();
        }
        for (Workout w : workouts) {
            w.getHrSamples().sort(Comparator.comparingLong(a -> a[0]));
        }
    }

    // ---------------- 轨迹归属 ----------------

    private static void attachRoutes(ZipFile zip, List<Workout> workouts) {
        if (workouts.isEmpty()) {
            return;
        }
        int matched = 0;
        for (Workout w : workouts) {
            if (w.hasGps()) {
                matched++;
            }
        }
        java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            if (matched >= workouts.size()) {
                break;
            }
            ZipEntry e = entries.nextElement();
            String name = e.getName();
            if (!name.toLowerCase().endsWith(".gpx")) {
                continue;
            }
            List<RawPoint> pts;
            try (InputStream in = zip.getInputStream(e)) {
                pts = GpxParser.parse(in);
            } catch (Exception ex) {
                continue;
            }
            if (pts.size() < 2 || pts.get(0).getTs() == null) {
                continue;
            }
            long first = pts.get(0).getTs();
            long last = pts.get(pts.size() - 1).getTs();
            for (Workout w : workouts) {
                if (w.hasGps()) {
                    continue;
                }
                if (first >= w.getStartMs() - HR_MARGIN_MS && last <= w.getEndMs() + HR_MARGIN_MS) {
                    w.setPoints(pts);
                    matched++;
                    break;
                }
            }
        }
    }

    // ---------------- 工具 ----------------

    private static XMLInputFactory newFactory() {
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_COALESCING, false);
        return factory;
    }

    /**
     * 定位 export.xml。中文系统的健康导出会把文件命名为「导出.xml」，
     * 且部分打包工具不写 UTF-8 标记导致文件名乱码，故按后缀 + 排除规则兜底。
     */
    private static ZipEntry findEntry(ZipFile zip, String suffix) {
        ZipEntry fallback = null;
        java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            if (e.isDirectory()) {
                continue;
            }
            String n = e.getName();
            String base = n.substring(n.lastIndexOf('/') + 1).toLowerCase();
            if (base.equals(suffix.toLowerCase())) {
                return e;
            }
            if (base.endsWith(".xml") && !base.contains("cda") && !base.contains("export_")) {
                if (fallback == null) {
                    fallback = e;
                }
            }
        }
        return fallback;
    }

    private static String attr(XMLStreamReader reader, String name) {
        return reader.getAttributeValue(null, name);
    }

    private static Long parseTimeMs(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(s.replaceFirst(" ", "T").replaceFirst(" ([+-]\\d{2})(\\d{2})$", "$1:$2"))
                    .toInstant().toEpochMilli();
        } catch (Exception ignore) {
            // fallthrough
        }
        try {
            return LocalDateTime.parse(s, APPLE_TIME).toInstant(ZoneOffset.ofHours(8)).toEpochMilli();
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer durationSeconds(String value, String unit) {
        Double v = parseDouble(value);
        if (v == null) {
            return null;
        }
        if (unit == null) {
            return (int) Math.round(v);
        }
        return switch (unit.toLowerCase()) {
            case "min" -> (int) Math.round(v * 60);
            case "hr" -> (int) Math.round(v * 3600);
            case "s", "sec" -> (int) Math.round(v);
            default -> (int) Math.round(v);
        };
    }

    private static Double distanceMeters(String value, String unit) {
        Double v = parseDouble(value);
        if (v == null) {
            return null;
        }
        if (unit == null) {
            return v;
        }
        return switch (unit.toLowerCase()) {
            case "km" -> v * 1000;
            case "mi" -> v * 1609.344;
            case "m" -> v;
            default -> v;
        };
    }

    private static Double parseDouble(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer parseInt(String s) {
        Double d = parseDouble(s);
        return d == null ? null : (int) Math.round(d);
    }
}
