package com.youlai.boot.module.run.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youlai.boot.framework.security.util.SecurityUtils;
import com.youlai.boot.module.run.mapper.RunRecordMapper;
import com.youlai.boot.module.run.mapper.RunUserProfileMapper;
import com.youlai.boot.module.run.model.entity.RunRecord;
import com.youlai.boot.module.run.model.entity.RunUserProfile;
import com.youlai.boot.module.run.model.form.RunProfileForm;
import com.youlai.boot.module.run.model.vo.RunProfileVO;
import com.youlai.boot.module.run.service.RunProfileService;
import com.youlai.boot.system.mapper.UserMapper;
import com.youlai.boot.system.model.entity.SysUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RunProfileServiceImpl implements RunProfileService {

    private final RunUserProfileMapper profileMapper;
    private final RunRecordMapper recordMapper;
    private final UserMapper userMapper;

    private static final int DEFAULT_MAX_HR = 185;
    private static final int DEFAULT_REST_HR = 60;

    private static final String[] ZONE_NAMES = {"恢复跑", "有氧耐力", "节奏跑", "乳酸阈值", "无氧耐力"};
    private static final String[] ZONE_DESC = {
            "轻松慢跑、热身与放松，可完整对话",
            "燃脂与基础耐力建设，占总跑量主体",
            "提升有氧能力，呼吸略吃力",
            "提高乳酸阈值，配速接近比赛强度",
            "间歇冲刺，提升最大摄氧量"
    };

    @Override
    public RunProfileVO getProfile() {
        Long userId = SecurityUtils.getUserId();
        RunUserProfile p = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                .eq(RunUserProfile::getUserId, userId).last("limit 1"));
        return buildVO(userId, p);
    }

    @Override
    public RunProfileVO saveProfile(RunProfileForm form) {
        Long userId = SecurityUtils.getUserId();
        RunUserProfile p = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                .eq(RunUserProfile::getUserId, userId).last("limit 1"));
        boolean insert = (p == null);
        if (insert) {
            p = new RunUserProfile();
            p.setUserId(userId);
        }
        p.setGender(form.getGender());
        p.setBirthDate(form.getBirthDate());
        p.setHeightCm(form.getHeightCm());
        p.setWeightKg(form.getWeightKg());
        p.setMaxHr(form.getMaxHr());
        p.setRestingHr(form.getRestingHr());
        p.setWeeklyGoalKm(form.getWeeklyGoalKm());
        if (insert) {
            profileMapper.insert(p);
        } else {
            profileMapper.updateById(p);
        }
        return buildVO(userId, p);
    }

    @Override
    public int[] hrParams() {
        Long userId = SecurityUtils.getUserId();
        RunUserProfile p = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                .eq(RunUserProfile::getUserId, userId).last("limit 1"));
        int maxHr = (p != null && p.getMaxHr() != null && p.getMaxHr() > 0) ? p.getMaxHr() : DEFAULT_MAX_HR;
        int restHr = (p != null && p.getRestingHr() != null && p.getRestingHr() > 0) ? p.getRestingHr() : DEFAULT_REST_HR;
        return new int[]{maxHr, restHr};
    }

    private RunProfileVO buildVO(Long userId, RunUserProfile p) {
        RunProfileVO vo = new RunProfileVO();
        vo.setUserId(userId);
        SysUser u = userMapper.selectById(userId);
        if (u != null) {
            vo.setNickname(u.getNickname());
            vo.setAvatar(u.getAvatar());
        }
        Integer age = null;
        if (p != null) {
            vo.setGender(p.getGender());
            vo.setBirthDate(p.getBirthDate());
            vo.setHeightCm(p.getHeightCm());
            vo.setWeightKg(p.getWeightKg());
            vo.setMaxHr(p.getMaxHr());
            vo.setRestingHr(p.getRestingHr());
            vo.setWeeklyGoalKm(p.getWeeklyGoalKm());
            if (p.getBirthDate() != null) {
                age = Period.between(p.getBirthDate(), LocalDate.now()).getYears();
            }
        }
        vo.setAge(age);
        int est = age != null ? (int) Math.round(208 - 0.7 * age) : 0;
        vo.setHrMaxEstimated(est > 0 ? est : null);
        int maxHr = (vo.getMaxHr() != null && vo.getMaxHr() > 0) ? vo.getMaxHr()
                : (est > 0 ? est : DEFAULT_MAX_HR);
        int restHr = (vo.getRestingHr() != null && vo.getRestingHr() > 0) ? vo.getRestingHr() : DEFAULT_REST_HR;
        vo.setMaxHrEffective(maxHr);
        vo.setRestingHrEffective(restHr);

        if (vo.getHeightCm() != null && vo.getHeightCm() > 0 && vo.getWeightKg() != null) {
            BigDecimal h = BigDecimal.valueOf(vo.getHeightCm()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            vo.setBmi(vo.getWeightKg().divide(h.multiply(h), 1, RoundingMode.HALF_UP));
        }

        // 心率区间（Karvonen 储备心率法）
        int hrr = Math.max(1, maxHr - restHr);
        List<RunProfileVO.HrZoneVO> zones = new ArrayList<>();
        for (int z = 1; z <= 5; z++) {
            double low = 50 + (z - 1) * 10;
            double high = low + 10;
            RunProfileVO.HrZoneVO hz = new RunProfileVO.HrZoneVO();
            hz.setZone(z);
            hz.setName(ZONE_NAMES[z - 1]);
            int lo = (int) Math.round(restHr + hrr * low / 100);
            int hi = (int) Math.round(restHr + hrr * high / 100);
            hz.setMinHr(lo);
            hz.setMaxHr(hi);
            hz.setRange((int) low + "% - " + (int) high + "% HRR · " + lo + "-" + hi + " bpm");
            hz.setDesc(ZONE_DESC[z - 1]);
            zones.add(hz);
        }
        vo.setZones(zones);

        // 跑量统计
        LocalDateTime weekStart = LocalDate.now().minusDays(6).atStartOfDay();
        List<RunRecord> all = recordMapper.selectList(new LambdaQueryWrapper<RunRecord>()
                .eq(RunRecord::getUserId, userId));
        long weekM = 0;
        int weekRuns = 0;
        long totalM = 0;
        for (RunRecord r : all) {
            int d = r.getDistanceM() == null ? 0 : r.getDistanceM();
            totalM += d;
            if (r.getStartTime() != null && !r.getStartTime().isBefore(weekStart)) {
                weekM += d;
                weekRuns++;
            }
        }
        vo.setWeeklyKm(km(weekM));
        vo.setWeeklyRuns(weekRuns);
        vo.setTotalKm(km(totalM));
        vo.setTotalRuns(all.size());
        if (vo.getWeeklyGoalKm() != null && vo.getWeeklyGoalKm().compareTo(BigDecimal.ZERO) > 0) {
            vo.setWeeklyGoalPercent(vo.getWeeklyKm()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(vo.getWeeklyGoalKm(), 0, RoundingMode.HALF_UP).intValue());
        }
        return vo;
    }

    private BigDecimal km(long meters) {
        return BigDecimal.valueOf(meters).divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP);
    }
}
