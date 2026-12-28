package com.youlai.boot.module.run.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youlai.boot.common.exception.BusinessException;
import com.youlai.boot.common.result.PageResult;
import com.youlai.boot.framework.security.util.SecurityUtils;
import com.youlai.boot.module.run.mapper.RunPointMapper;
import com.youlai.boot.module.run.mapper.RunRecordMapper;
import com.youlai.boot.module.run.mapper.RunSplitMapper;
import com.youlai.boot.module.run.mapper.RunUserProfileMapper;
import com.youlai.boot.module.run.model.entity.RunPoint;
import com.youlai.boot.module.run.model.entity.RunRecord;
import com.youlai.boot.module.run.model.entity.RunSplit;
import com.youlai.boot.module.run.model.entity.RunUserProfile;
import com.youlai.boot.module.run.model.query.RunRecordQuery;
import com.youlai.boot.module.run.model.vo.AppleHealthImportVO;
import com.youlai.boot.module.run.model.vo.RunImportResultVO;
import com.youlai.boot.module.run.model.vo.RunPointVO;
import com.youlai.boot.module.run.model.vo.RunRecordDetailVO;
import com.youlai.boot.module.run.model.vo.RunRecordVO;
import com.youlai.boot.module.run.model.vo.RunSplitVO;
import com.youlai.boot.module.run.service.RunService;
import com.youlai.boot.module.run.util.AnalyzeResult;
import com.youlai.boot.module.run.util.AppleHealthParser;
import com.youlai.boot.module.run.util.GpxParser;
import com.youlai.boot.module.run.util.RawPoint;
import com.youlai.boot.module.run.util.TrackAnalyzer;
import com.youlai.boot.module.run.util.TrimpCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 跑步训练服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RunServiceImpl implements RunService {

    private final RunRecordMapper recordMapper;
    private final RunPointMapper pointMapper;
    private final RunSplitMapper splitMapper;
    private final RunUserProfileMapper profileMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RunImportResultVO importGpx(MultipartFile file) {
        long begin = System.currentTimeMillis();
        Long userId = SecurityUtils.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传 GPX 文件");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".gpx")) {
            throw new BusinessException("仅支持 .gpx 文件");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            throw new BusinessException("读取文件失败");
        }
        String uuid = sha256(bytes);

        // 幂等：同一文件重复导入直接跳过
        RunRecord exist = recordMapper.selectOne(new LambdaQueryWrapper<RunRecord>()
                .eq(RunRecord::getUserId, userId)
                .eq(RunRecord::getSource, "GPX")
                .eq(RunRecord::getSourceUuid, uuid));
        if (exist != null) {
            RunImportResultVO vo = new RunImportResultVO();
            vo.setRecordId(exist.getId());
            vo.setDistanceM(exist.getDistanceM());
            vo.setDurationS(exist.getDurationS());
            vo.setAvgPace(avgPace(exist.getDurationS(), exist.getDistanceM()));
            vo.setMessage("该文件已导入过，已跳过");
            return vo;
        }

        List<RawPoint> raw;
        try (InputStream in = new java.io.ByteArrayInputStream(bytes)) {
            raw = GpxParser.parse(in);
        } catch (Exception e) {
            log.warn("GPX 解析失败", e);
            throw new BusinessException("GPX 解析失败：" + e.getMessage());
        }
        if (raw.size() < 2) {
            throw new BusinessException("GPX 中未找到有效轨迹点");
        }

        RunUserProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                .eq(RunUserProfile::getUserId, userId));
        Integer maxHrCfg = profile != null ? profile.getMaxHr() : null;
        Integer restHrCfg = profile != null ? profile.getRestingHr() : null;

        AnalyzeResult r = TrackAnalyzer.analyze(raw, maxHrCfg, restHrCfg);

        // 入库：记录
        RunRecord record = new RunRecord();
        record.setUserId(userId);
        record.setSource("GPX");
        record.setSourceUuid(uuid);
        record.setSportType("RUN");
        record.setTitle(fileName);
        record.setStartTime(r.getPoints().get(0).getTs());
        record.setEndTime(r.getPoints().get(r.getPoints().size() - 1).getTs());
        record.setDurationS(r.getDurationS());
        record.setDistanceM(r.getDistanceM());
        record.setAvgHr(r.getAvgHr());
        record.setMaxHr(r.getMaxHr());
        record.setElevationGain(r.getElevationGain());
        record.setHasGps(1);
        // 热量估算：体重(kg) × 距离(km) × 1.036（跑步经验系数）
        if (profile != null && profile.getWeightKg() != null && profile.getWeightKg().doubleValue() > 0) {
            record.setCalories((int) Math.round(profile.getWeightKg().doubleValue() * (r.getDistanceM() / 1000.0) * 1.036));
        }
        recordMapper.insert(record);

        // 入库：轨迹点
        for (RunPoint p : r.getPoints()) {
            p.setRecordId(record.getId());
            pointMapper.insert(p);
        }
        // 入库：分段
        for (RunSplit s : r.getSplits()) {
            s.setRecordId(record.getId());
            splitMapper.insert(s);
        }

        RunImportResultVO vo = new RunImportResultVO();
        vo.setRecordId(record.getId());
        vo.setDistanceM(r.getDistanceM());
        vo.setDurationS(r.getDurationS());
        vo.setAvgPace(avgPace(r.getDurationS(), r.getDistanceM()));
        vo.setAvgHr(r.getAvgHr());
        vo.setMaxHr(r.getMaxHr());
        vo.setPointCount(r.getPoints().size());
        vo.setSplitCount(r.getSplits().size());
        vo.setCostMs(System.currentTimeMillis() - begin);
        vo.setMessage("导入成功（清洗漂移点 " + r.getDroppedPoints() + " 个）");
        return vo;
    }

    @Override
    public PageResult<RunRecordVO> getRecordPage(RunRecordQuery query) {
        Long userId = SecurityUtils.getUserId();
        LambdaQueryWrapper<RunRecord> wrapper = new LambdaQueryWrapper<RunRecord>()
                .eq(RunRecord::getUserId, userId)
                .ge(query.getStartDate() != null, RunRecord::getStartTime,
                        query.getStartDate() != null ? query.getStartDate().atStartOfDay() : null)
                .lt(query.getEndDate() != null, RunRecord::getStartTime,
                        query.getEndDate() != null ? query.getEndDate().plusDays(1).atStartOfDay() : null)
                .eq(query.getSource() != null && !query.getSource().isBlank(), RunRecord::getSource, query.getSource())
                .orderByDesc(RunRecord::getStartTime);
        Page<RunRecord> page = recordMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        Page<RunRecordVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        int[] hr = hrOf(userId);
        voPage.setRecords(page.getRecords().stream().map(r -> toVO(r, hr)).toList());
        return PageResult.success(voPage);
    }

    @Override
    public RunRecordDetailVO getRecordDetail(Long id) {
        Long userId = SecurityUtils.getUserId();
        RunRecord record = recordMapper.selectById(id);
        if (record == null || !record.getUserId().equals(userId)) {
            throw new BusinessException("记录不存在");
        }
        RunRecordDetailVO vo = new RunRecordDetailVO();
        vo.setRecord(toVO(record, hrOf(userId)));

        List<RunPoint> points = pointMapper.selectList(new LambdaQueryWrapper<RunPoint>()
                .eq(RunPoint::getRecordId, id).orderByAsc(RunPoint::getSeq));
        List<RunSplit> splits = splitMapper.selectList(new LambdaQueryWrapper<RunSplit>()
                .eq(RunSplit::getRecordId, id).orderByAsc(RunSplit::getKmIndex));

        // 分段配速分级（1 很快 → 5 很慢），以本次记录平均配速为基准，用于地图着色
        Integer avgPace = avgPace(record.getDurationS(), record.getDistanceM());

        vo.setPoints(points.stream().map(this::toPointVO).toList());
        vo.setSplits(splits.stream().map(s -> toSplitVO(s, avgPace)).toList());

        // 心率区间时长
        RunUserProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                .eq(RunUserProfile::getUserId, userId));
        int maxHr = profile != null && profile.getMaxHr() != null ? profile.getMaxHr() : 190;
        int restHr = profile != null && profile.getRestingHr() != null ? profile.getRestingHr() : 60;
        vo.setMaxHrSetting(maxHr);
        vo.setRestingHrSetting(restHr);

        Map<Integer, Integer> zoneSeconds = new LinkedHashMap<>();
        for (int z = 1; z <= 5; z++) {
            zoneSeconds.put(z, 0);
        }
        for (int i = 1; i < points.size(); i++) {
            Integer hr = points.get(i).getHr();
            if (hr == null || hr <= 0) {
                continue;
            }
            LocalDateTime t1 = points.get(i - 1).getTs();
            LocalDateTime t2 = points.get(i).getTs();
            int dt = 0;
            if (t1 != null && t2 != null) {
                dt = (int) Math.max(0, java.time.Duration.between(t1, t2).getSeconds());
            }
            zoneSeconds.merge(TrackAnalyzer.zoneOf(hr, maxHr, restHr), dt, Integer::sum);
        }
        vo.setZoneSeconds(zoneSeconds);
        return vo;
    }

    @Override
    public boolean deleteRecord(Long id) {
        Long userId = SecurityUtils.getUserId();
        RunRecord record = recordMapper.selectById(id);
        if (record == null || !record.getUserId().equals(userId)) {
            throw new BusinessException("记录不存在");
        }
        pointMapper.delete(new LambdaQueryWrapper<RunPoint>().eq(RunPoint::getRecordId, id));
        splitMapper.delete(new LambdaQueryWrapper<RunSplit>().eq(RunSplit::getRecordId, id));
        return recordMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppleHealthImportVO importAppleHealth(MultipartFile file, int limit) {
        long begin = System.currentTimeMillis();
        Long userId = SecurityUtils.getUserId();
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传 Apple 健康导出包 export.zip");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".zip")) {
            throw new BusinessException("仅支持 .zip 格式的 Apple 健康导出包");
        }
        int max = limit > 0 ? Math.min(limit, 200) : 20;

        java.io.File tmp = null;
        try {
            tmp = java.io.File.createTempFile("apple-health-", ".zip");
            file.transferTo(tmp);
            List<AppleHealthParser.Workout> workouts;
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(tmp)) {
                workouts = AppleHealthParser.parse(zip, max);
            }
            if (workouts.isEmpty()) {
                throw new BusinessException("导出包内没有跑步记录（Workout）");
            }

            RunUserProfile profile = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                    .eq(RunUserProfile::getUserId, userId));
            Integer maxHrCfg = profile != null ? profile.getMaxHr() : null;
            Integer restHrCfg = profile != null ? profile.getRestingHr() : null;

            AppleHealthImportVO vo = new AppleHealthImportVO();
            vo.setTotal(workouts.size());
            vo.setImported(0);
            vo.setSkipped(0);
            vo.setFailed(0);
            vo.setWithGps(0);

            // 由旧到新入库，保证记录 id 顺序与时间一致
            List<AppleHealthParser.Workout> ordered = new ArrayList<>(workouts);
            ordered.sort(java.util.Comparator.comparingLong(w -> w.getStartMs() == null ? 0L : w.getStartMs()));

            for (AppleHealthParser.Workout w : ordered) {
                try {
                    String key = w.getUuid() != null && !w.getUuid().isBlank()
                            ? w.getUuid() : String.valueOf(w.getStartMs());
                    String uuid = sha256(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    RunRecord exist = recordMapper.selectOne(new LambdaQueryWrapper<RunRecord>()
                            .eq(RunRecord::getUserId, userId)
                            .eq(RunRecord::getSource, "APPLE")
                            .eq(RunRecord::getSourceUuid, uuid));
                    if (exist != null) {
                        vo.setSkipped(vo.getSkipped() + 1);
                        continue;
                    }
                    RunImportResultVO item = saveAppleWorkout(w, userId, uuid, profile, maxHrCfg, restHrCfg);
                    vo.getRecords().add(item);
                    vo.setImported(vo.getImported() + 1);
                    if (item.getHasGps() != null && item.getHasGps() == 1) {
                        vo.setWithGps(vo.getWithGps() + 1);
                    }
                } catch (Exception e) {
                    log.warn("Apple 健康跑步记录导入失败：{}", e.getMessage());
                    vo.setFailed(vo.getFailed() + 1);
                }
            }
            vo.setMessage("解析 " + vo.getTotal() + " 次跑步：导入 " + vo.getImported() + " 条，跳过已存在 "
                    + vo.getSkipped() + " 条" + (vo.getFailed() > 0 ? "，失败 " + vo.getFailed() + " 条" : "")
                    + "，带轨迹 " + vo.getWithGps() + " 条（耗时 " + (System.currentTimeMillis() - begin) + " ms）");
            return vo;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Apple 健康数据解析失败", e);
            throw new BusinessException("Apple 健康数据解析失败：" + e.getMessage());
        } finally {
            if (tmp != null) {
                tmp.delete();
            }
        }
    }

    /**
     * 单次 Apple 跑步入库：有轨迹走 TrackAnalyzer（并注入心率采样），无轨迹仅按 Workout 统计入库
     */
    private RunImportResultVO saveAppleWorkout(AppleHealthParser.Workout w, Long userId, String uuid,
                                               RunUserProfile profile, Integer maxHrCfg, Integer restHrCfg) {
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        LocalDateTime start = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(w.getStartMs()), zone);
        LocalDateTime end = w.getEndMs() != null
                ? LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(w.getEndMs()), zone)
                : start.plusSeconds(w.getDurationS() == null ? 0 : w.getDurationS());

        List<RunPoint> points = new ArrayList<>();
        List<RunSplit> splits = new ArrayList<>();
        AnalyzeResult r = null;
        if (w.hasGps()) {
            for (RawPoint p : w.getPoints()) {
                Integer hr = hrAt(w.getHrSamples(), p.getTs());
                if (hr != null) {
                    p.setHr(hr);
                }
            }
            r = TrackAnalyzer.analyze(w.getPoints(), maxHrCfg, restHrCfg);
            points = r.getPoints();
            splits = r.getSplits();
        }

        Integer distanceM = r != null && r.getDistanceM() > 0
                ? r.getDistanceM()
                : (w.getDistanceM() == null ? null : (int) Math.round(w.getDistanceM()));
        Integer durationS = r != null && r.getDurationS() > 0 ? r.getDurationS() : w.getDurationS();
        if (distanceM == null || distanceM <= 0 || durationS == null || durationS <= 0) {
            throw new BusinessException("缺少距离或时长，跳过");
        }

        RunRecord record = new RunRecord();
        record.setUserId(userId);
        record.setSource("APPLE");
        record.setSourceUuid(uuid);
        record.setSportType("RUN");
        record.setTitle("Apple Watch 跑步 · " + start.format(java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")));
        record.setStartTime(start);
        record.setEndTime(end);
        record.setDurationS(durationS);
        record.setDistanceM(distanceM);
        record.setAvgHr(r != null && r.getAvgHr() != null ? r.getAvgHr() : w.getAvgHr());
        record.setMaxHr(r != null && r.getMaxHr() != null ? r.getMaxHr() : w.getMaxHr());
        record.setElevationGain(r != null ? r.getElevationGain() : 0);
        if (w.getCalories() != null && w.getCalories() > 0) {
            record.setCalories(w.getCalories());
        } else if (profile != null && profile.getWeightKg() != null && profile.getWeightKg().doubleValue() > 0) {
            record.setCalories((int) Math.round(profile.getWeightKg().doubleValue() * (distanceM / 1000.0) * 1.036));
        }
        record.setHasGps(w.hasGps() ? 1 : 0);
        recordMapper.insert(record);

        for (RunPoint p : points) {
            p.setRecordId(record.getId());
            pointMapper.insert(p);
        }
        for (RunSplit s : splits) {
            s.setRecordId(record.getId());
            splitMapper.insert(s);
        }

        RunImportResultVO vo = new RunImportResultVO();
        vo.setRecordId(record.getId());
        vo.setTitle(record.getTitle());
        vo.setDistanceM(distanceM);
        vo.setDurationS(durationS);
        vo.setAvgPace(avgPace(durationS, distanceM));
        vo.setAvgHr(record.getAvgHr());
        vo.setMaxHr(record.getMaxHr());
        vo.setHasGps(record.getHasGps());
        vo.setPointCount(points.size());
        vo.setSplitCount(splits.size());
        vo.setMessage(w.hasGps() ? "含 GPS 轨迹" : "仅统计（无轨迹）");
        return vo;
    }

    /** 取时间戳最近的心率采样（±15 秒内） */
    private Integer hrAt(List<long[]> samples, Long ts) {
        if (samples == null || samples.isEmpty() || ts == null) {
            return null;
        }
        int lo = 0;
        int hi = samples.size() - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (samples.get(mid)[0] < ts) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        long[] best = samples.get(lo);
        long diff = Math.abs(best[0] - ts);
        if (lo > 0) {
            long[] prev = samples.get(lo - 1);
            long d2 = Math.abs(prev[0] - ts);
            if (d2 < diff) {
                best = prev;
                diff = d2;
            }
        }
        return diff <= 15_000L ? (int) best[1] : null;
    }

    // ---------------- 转换与工具 ----------------

    private int[] hrOf(Long userId) {
        RunUserProfile p = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                .eq(RunUserProfile::getUserId, userId).last("limit 1"));
        int maxHr = p != null && p.getMaxHr() != null ? p.getMaxHr() : 190;
        int restHr = p != null && p.getRestingHr() != null ? p.getRestingHr() : 60;
        int gender = p != null && p.getGender() != null ? p.getGender() : 1;
        return new int[]{maxHr, restHr, gender};
    }

    private RunRecordVO toVO(RunRecord r, int[] hr) {
        RunRecordVO vo = new RunRecordVO();
        vo.setId(r.getId());
        vo.setSource(r.getSource());
        vo.setTitle(r.getTitle());
        vo.setStartTime(r.getStartTime());
        vo.setEndTime(r.getEndTime());
        vo.setDurationS(r.getDurationS());
        vo.setDistanceM(r.getDistanceM());
        vo.setAvgHr(r.getAvgHr());
        vo.setMaxHr(r.getMaxHr());
        vo.setCalories(r.getCalories());
        vo.setElevationGain(r.getElevationGain());
        vo.setHasGps(r.getHasGps());
        vo.setAvgPace(avgPace(r.getDurationS(), r.getDistanceM()));
        if (r.getDurationS() != null) {
            double t = TrimpCalculator.trimp(r.getDurationS(), r.getAvgHr(), hr[0], hr[1], hr[2]);
            vo.setTrimp(Math.round(t * 10) / 10.0);
        }
        return vo;
    }

    private RunPointVO toPointVO(RunPoint p) {
        RunPointVO vo = new RunPointVO();
        vo.setSeq(p.getSeq());
        vo.setTs(p.getTs());
        vo.setLat(p.getLat() == null ? null : p.getLat().doubleValue());
        vo.setLng(p.getLng() == null ? null : p.getLng().doubleValue());
        vo.setEle(p.getEle() == null ? null : p.getEle().doubleValue());
        vo.setHr(p.getHr());
        vo.setSpeed(p.getSpeed() == null ? null : p.getSpeed().doubleValue());
        vo.setCadence(p.getCadence());
        return vo;
    }

    private RunSplitVO toSplitVO(RunSplit s, Integer avgPace) {
        RunSplitVO vo = new RunSplitVO();
        vo.setKmIndex(s.getKmIndex());
        vo.setDistanceM(s.getDistanceM());
        vo.setDurationS(s.getDurationS());
        vo.setPaceSPerKm(s.getPaceSPerKm());
        vo.setAvgHr(s.getAvgHr());
        vo.setMaxHr(s.getMaxHr());
        vo.setHrZone(s.getHrZone());
        vo.setElevationGain(s.getElevationGain());
        if (s.getPaceSPerKm() != null && avgPace != null && s.getPaceSPerKm() > 0) {
            int diff = s.getPaceSPerKm() - avgPace;
            int level = diff <= -15 ? 1 : diff <= -5 ? 2 : diff < 5 ? 3 : diff < 15 ? 4 : 5;
            vo.setPaceLevel(level);
        } else {
            vo.setPaceLevel(3);
        }
        return vo;
    }

    private Integer avgPace(Integer durationS, Integer distanceM) {
        if (durationS == null || distanceM == null || distanceM <= 0) {
            return null;
        }
        return (int) Math.round(durationS / (distanceM / 1000.0));
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (Exception e) {
            throw new BusinessException("计算文件摘要失败");
        }
    }
}
