package com.youlai.boot.module.run.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youlai.boot.framework.security.util.SecurityUtils;
import com.youlai.boot.module.run.mapper.RunRecordMapper;
import com.youlai.boot.module.run.mapper.RunUserProfileMapper;
import com.youlai.boot.module.run.model.entity.RunRecord;
import com.youlai.boot.module.run.model.entity.RunUserProfile;
import com.youlai.boot.module.run.model.vo.RunLoadVO;
import com.youlai.boot.module.run.service.RunLoadService;
import com.youlai.boot.module.run.util.TrimpCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RunLoadServiceImpl implements RunLoadService {

    private final RunRecordMapper recordMapper;
    private final RunUserProfileMapper profileMapper;

    private static final int DEFAULT_MAX_HR = 185;
    private static final int DEFAULT_REST_HR = 60;

    @Override
    public RunLoadVO load(int days) {
        if (days < 7) {
            days = 7;
        }
        if (days > 365) {
            days = 365;
        }
        Long userId = SecurityUtils.getUserId();
        RunUserProfile p = profileMapper.selectOne(new LambdaQueryWrapper<RunUserProfile>()
                .eq(RunUserProfile::getUserId, userId).last("limit 1"));
        int maxHr = (p != null && p.getMaxHr() != null && p.getMaxHr() > 0) ? p.getMaxHr() : DEFAULT_MAX_HR;
        int restHr = (p != null && p.getRestingHr() != null && p.getRestingHr() > 0) ? p.getRestingHr() : DEFAULT_REST_HR;
        int gender = (p != null && p.getGender() != null) ? p.getGender() : 1;

        LocalDate today = LocalDate.now();
        LocalDate windowStart = today.minusDays(days - 1L);
        LocalDate start = windowStart;

        List<RunRecord> records = recordMapper.selectList(new LambdaQueryWrapper<RunRecord>()
                .eq(RunRecord::getUserId, userId));
        Map<LocalDate, Double> daily = new HashMap<>();
        int sessions = 0;
        double sumTrimp = 0;
        double maxTrimp = 0;
        double weeklyTrimp = 0;
        double prevWeekTrimp = 0;

        for (RunRecord r : records) {
            if (r.getStartTime() == null) {
                continue;
            }
            LocalDate d = r.getStartTime().toLocalDate();
            double t = TrimpCalculator.trimp(r.getDurationS(), r.getAvgHr(), maxHr, restHr, gender);
            daily.merge(d, t, Double::sum);
            if (d.isBefore(start)) {
                start = d;
            }
            if (!d.isBefore(windowStart) && !d.isAfter(today)) {
                sessions++;
                sumTrimp += t;
                if (t > maxTrimp) {
                    maxTrimp = t;
                }
            }
            if (!d.isBefore(today.minusDays(6)) && !d.isAfter(today)) {
                weeklyTrimp += t;
            } else if (!d.isBefore(today.minusDays(13)) && d.isBefore(today.minusDays(6))) {
                prevWeekTrimp += t;
            }
        }

        // EWMA: CTL(42天) 体能, ATL(7天) 疲劳, TSB = CTL - ATL
        double ctl = 0;
        double atl = 0;
        List<RunLoadVO.LoadPointVO> series = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(today); d = d.plusDays(1)) {
            double t = daily.getOrDefault(d, 0.0);
            ctl += (t - ctl) / 42.0;
            atl += (t - atl) / 7.0;
            if (!d.isBefore(windowStart)) {
                RunLoadVO.LoadPointVO pt = new RunLoadVO.LoadPointVO();
                pt.setDate(d.toString());
                pt.setTrimp(TrimpCalculator.round1(t));
                pt.setCtl(TrimpCalculator.round1(ctl));
                pt.setAtl(TrimpCalculator.round1(atl));
                pt.setTsb(TrimpCalculator.round1(ctl - atl));
                series.add(pt);
            }
        }

        RunLoadVO vo = new RunLoadVO();
        vo.setSeries(series);
        vo.setCtl(TrimpCalculator.round1(ctl));
        vo.setAtl(TrimpCalculator.round1(atl));
        vo.setTsb(TrimpCalculator.round1(ctl - atl));
        vo.setDays(days);
        vo.setSessions(sessions);
        vo.setWeeklyTrimp(TrimpCalculator.round1(weeklyTrimp));
        vo.setPrevWeekTrimp(TrimpCalculator.round1(prevWeekTrimp));
        vo.setAvgTrimp(sessions > 0 ? TrimpCalculator.round1(sumTrimp / sessions) : 0.0);
        vo.setMaxTrimp(TrimpCalculator.round1(maxTrimp));
        if (prevWeekTrimp > 0.5) {
            vo.setWeeklyChange((int) Math.round((weeklyTrimp - prevWeekTrimp) * 100 / prevWeekTrimp));
        }

        double tsb = ctl - atl;
        String status;
        String text;
        String advice;
        if (ctl < 5) {
            status = "START";
            text = "起步期";
            advice = "训练负荷还很低，建议每周 3 次轻松跑起步，先把有氧基础打起来。";
        } else if (tsb > 5) {
            status = "FRESH";
            text = "状态新鲜";
            advice = "体能在积累而疲劳已消退，适合安排测试或重点课，注意别放太久导致体能回落。";
        } else if (tsb >= -10) {
            status = "NEUTRAL";
            text = "负荷平衡";
            advice = "训练与恢复处在良性区间，按计划推进即可。";
        } else if (tsb >= -20) {
            status = "FATIGUE";
            text = "疲劳累积";
            advice = "疲劳偏深，接下来 2-3 天以降量慢跑为主，睡够再上强度。";
        } else {
            status = "OVER";
            text = "过度训练风险";
            advice = "TSB 低于 -20，建议立即减量休息，连续高负荷容易受伤。";
        }
        vo.setStatus(status);
        vo.setStatusText(text);
        vo.setAdvice(advice);
        return vo;
    }
}
