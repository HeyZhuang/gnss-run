package com.youlai.boot.module.run.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.youlai.boot.common.exception.BusinessException;
import com.youlai.boot.framework.security.util.SecurityUtils;
import com.youlai.boot.module.run.mapper.RunRecordMapper;
import com.youlai.boot.module.run.mapper.TrainPlanItemMapper;
import com.youlai.boot.module.run.mapper.TrainPlanMapper;
import com.youlai.boot.module.run.model.entity.RunRecord;
import com.youlai.boot.module.run.model.entity.TrainPlan;
import com.youlai.boot.module.run.model.entity.TrainPlanItem;
import com.youlai.boot.module.run.model.form.TrainPlanForm;
import com.youlai.boot.module.run.model.vo.TrainPlanDetailVO;
import com.youlai.boot.module.run.model.vo.TrainPlanItemVO;
import com.youlai.boot.module.run.model.vo.TrainPlanVO;
import com.youlai.boot.module.run.service.TrainPlanService;
import com.youlai.boot.module.run.util.TrainPlanGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TrainPlanServiceImpl implements TrainPlanService {

    private final TrainPlanMapper planMapper;
    private final TrainPlanItemMapper itemMapper;
    private final RunRecordMapper recordMapper;

    private static final String[] STATUS_LABELS = {"草稿", "进行中", "已完成", "已中止"};

    @Override
    public List<TrainPlanVO> list() {
        Long userId = SecurityUtils.getUserId();
        List<TrainPlan> plans = planMapper.selectList(new LambdaQueryWrapper<TrainPlan>()
                .eq(TrainPlan::getUserId, userId)
                .orderByDesc(TrainPlan::getId));
        List<TrainPlanVO> out = new ArrayList<>();
        for (TrainPlan p : plans) {
            List<TrainPlanItem> items = itemsOf(p.getId());
            out.add(toVO(p, items));
        }
        return out;
    }

    @Override
    public TrainPlanDetailVO detail(Long planId) {
        TrainPlan p = requireOwn(planId);
        List<TrainPlanItem> items = itemsOf(planId);
        TrainPlanDetailVO d = new TrainPlanDetailVO();
        TrainPlanVO vo = toVO(p, items);
        d.setPlan(vo);
        List<TrainPlanItemVO> itemVOs = new ArrayList<>();
        for (TrainPlanItem it : items) {
            itemVOs.add(toItemVO(it));
        }
        d.setItems(itemVOs);
        d.setWeeks(weekSummaries(p, items));
        return d;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TrainPlanDetailVO create(TrainPlanForm form) {
        Long userId = SecurityUtils.getUserId();
        String goal = form.getGoalType() == null ? "10K" : form.getGoalType().toUpperCase();
        if (!"5K".equals(goal) && !"10K".equals(goal) && !"HM".equals(goal) && !"FM".equals(goal)) {
            throw new BusinessException("目标类型只能是 5K / 10K / HM / FM");
        }
        int weeks = form.getWeeks() == null ? 8 : form.getWeeks();
        if (weeks < 2 || weeks > 24) {
            throw new BusinessException("周期需在 2-24 周之间");
        }
        LocalDate start = form.getStartDate() == null ? LocalDate.now() : form.getStartDate();

        TrainPlan p = new TrainPlan();
        p.setUserId(userId);
        p.setName(form.getName() == null || form.getName().isBlank()
                ? TrainPlanGenerator.goalLabel(goal) + " " + weeks + " 周训练计划" : form.getName());
        p.setGoalType(goal);
        p.setWeeks(weeks);
        p.setStartDate(start);
        p.setEndDate(start.plusDays((long) weeks * 7 - 1));
        p.setStatus(0);
        p.setDescription(form.getDescription());
        planMapper.insert(p);

        List<TrainPlanItem> items = TrainPlanGenerator.generate(p);
        BigDecimal totalKm = BigDecimal.ZERO;
        for (TrainPlanItem it : items) {
            itemMapper.insert(it);
            if (it.getTargetDistanceM() != null) {
                totalKm = totalKm.add(BigDecimal.valueOf(it.getTargetDistanceM()));
            }
        }
        p.setTotalDistanceKm(totalKm.divide(BigDecimal.valueOf(1000), 1, RoundingMode.HALF_UP));
        planMapper.updateById(p);
        return detail(p.getId());
    }

    @Override
    public TrainPlanDetailVO update(Long planId, TrainPlanForm form) {
        TrainPlan p = requireOwn(planId);
        if (form.getName() != null && !form.getName().isBlank()) {
            p.setName(form.getName());
        }
        if (form.getDescription() != null) {
            p.setDescription(form.getDescription());
        }
        if (form.getStatus() != null && form.getStatus() >= 0 && form.getStatus() <= 3) {
            p.setStatus(form.getStatus());
        }
        planMapper.updateById(p);
        return detail(planId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long planId) {
        TrainPlan p = requireOwn(planId);
        itemMapper.delete(new LambdaQueryWrapper<TrainPlanItem>().eq(TrainPlanItem::getPlanId, p.getId()));
        planMapper.deleteById(p.getId());
    }

    @Override
    public TrainPlanDetailVO start(Long planId) {
        TrainPlan p = requireOwn(planId);
        p.setStatus(1);
        planMapper.updateById(p);
        return detail(planId);
    }

    @Override
    public TrainPlanItemVO updateItemStatus(Long itemId, Integer status) {
        Long userId = SecurityUtils.getUserId();
        TrainPlanItem it = itemMapper.selectById(itemId);
        if (it == null || !userId.equals(it.getUserId())) {
            throw new BusinessException("训练条目不存在");
        }
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException("状态不合法");
        }
        it.setStatus(status);
        if (status != 1) {
            it.setMatchedRecordId(null);
            it.setMatchScore(null);
        }
        itemMapper.updateById(it);
        // updateById 不会把 null 写回，这里用 UpdateWrapper 清空匹配字段
        if (status != 1) {
            itemMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<TrainPlanItem>()
                    .eq(TrainPlanItem::getId, itemId)
                    .set(TrainPlanItem::getMatchedRecordId, null)
                    .set(TrainPlanItem::getMatchScore, null));
        }
        return toItemVO(itemMapper.selectById(itemId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int autoMatch(Long planId) {
        TrainPlan p = requireOwn(planId);
        Long userId = SecurityUtils.getUserId();
        List<TrainPlanItem> items = itemsOf(planId);
        LocalDateTime from = p.getStartDate().minusDays(1).atStartOfDay();
        LocalDateTime to = p.getEndDate().plusDays(2).atStartOfDay();
        List<RunRecord> records = recordMapper.selectList(new LambdaQueryWrapper<RunRecord>()
                .eq(RunRecord::getUserId, userId)
                .ge(RunRecord::getStartTime, from)
                .lt(RunRecord::getStartTime, to)
                .orderByAsc(RunRecord::getStartTime));

        Set<Long> used = new HashSet<>();
        for (TrainPlanItem it : items) {
            if (it.getMatchedRecordId() != null) {
                used.add(it.getMatchedRecordId());
            }
        }

        int matched = 0;
        for (TrainPlanItem it : items) {
            if ("REST".equals(it.getItemType()) || "STRENGTH".equals(it.getItemType())) {
                continue;
            }
            if (it.getStatus() != null && it.getStatus() == 1) {
                continue;
            }
            RunRecord best = null;
            int bestScore = 0;
            for (RunRecord r : records) {
                if (used.contains(r.getId()) || r.getStartTime() == null || r.getDistanceM() == null) {
                    continue;
                }
                long dayDiff = Math.abs(java.time.temporal.ChronoUnit.DAYS.between(
                        it.getPlanDate(), r.getStartTime().toLocalDate()));
                if (dayDiff > 1) {
                    continue;
                }
                int target = it.getTargetDistanceM() == null ? 0 : it.getTargetDistanceM();
                double distRatio = target > 0 ? Math.abs(r.getDistanceM() - target) / (double) target : 1;
                if (target > 0 && distRatio > 0.35) {
                    continue;
                }
                int score = (int) Math.round(100 - dayDiff * 25 - distRatio * 60);
                if (score > bestScore) {
                    bestScore = score;
                    best = r;
                }
            }
            if (best != null) {
                it.setStatus(1);
                it.setMatchedRecordId(best.getId());
                it.setMatchScore(Math.min(100, bestScore));
                itemMapper.updateById(it);
                used.add(best.getId());
                matched++;
            }
        }
        return matched;
    }

    // ---------------- helpers ----------------

    private TrainPlan requireOwn(Long planId) {
        Long userId = SecurityUtils.getUserId();
        TrainPlan p = planMapper.selectById(planId);
        if (p == null || !userId.equals(p.getUserId())) {
            throw new BusinessException("训练计划不存在");
        }
        return p;
    }

    private List<TrainPlanItem> itemsOf(Long planId) {
        return itemMapper.selectList(new LambdaQueryWrapper<TrainPlanItem>()
                .eq(TrainPlanItem::getPlanId, planId)
                .orderByAsc(TrainPlanItem::getWeekIndex)
                .orderByAsc(TrainPlanItem::getDayOfWeek));
    }

    private TrainPlanVO toVO(TrainPlan p, List<TrainPlanItem> items) {
        TrainPlanVO vo = new TrainPlanVO();
        vo.setId(p.getId());
        vo.setName(p.getName());
        vo.setGoalType(p.getGoalType());
        vo.setGoalLabel(TrainPlanGenerator.goalLabel(p.getGoalType()));
        vo.setStartDate(p.getStartDate());
        vo.setEndDate(p.getEndDate());
        vo.setWeeks(p.getWeeks());
        vo.setStatus(p.getStatus());
        vo.setStatusLabel(STATUS_LABELS[Math.max(0, Math.min(3, p.getStatus() == null ? 0 : p.getStatus()))]);
        vo.setTotalDistanceKm(p.getTotalDistanceKm());
        vo.setDescription(p.getDescription());
        int runItems = 0;
        int done = 0;
        int skipped = 0;
        for (TrainPlanItem it : items) {
            boolean isRun = !"REST".equals(it.getItemType()) && !"STRENGTH".equals(it.getItemType());
            if (isRun) {
                runItems++;
            }
            if (it.getStatus() != null && it.getStatus() == 1 && isRun) {
                done++;
            }
            if (it.getStatus() != null && it.getStatus() == 2 && isRun) {
                skipped++;
            }
        }
        vo.setTotalItems(items.size());
        vo.setRunItems(runItems);
        vo.setDoneItems(done);
        vo.setSkippedItems(skipped);
        vo.setProgress(runItems > 0 ? (int) Math.round(done * 100.0 / runItems) : 0);
        LocalDate today = LocalDate.now();
        int cw = 1;
        if (p.getStartDate() != null && today.isAfter(p.getStartDate())) {
            cw = (int) (java.time.temporal.ChronoUnit.DAYS.between(p.getStartDate(), today) / 7) + 1;
        }
        vo.setCurrentWeek(Math.max(1, Math.min(p.getWeeks() == null ? 1 : p.getWeeks(), cw)));
        return vo;
    }

    private TrainPlanItemVO toItemVO(TrainPlanItem it) {
        TrainPlanItemVO v = new TrainPlanItemVO();
        v.setId(it.getId());
        v.setWeekIndex(it.getWeekIndex());
        v.setDayOfWeek(it.getDayOfWeek());
        v.setDayLabel(TrainPlanGenerator.dayLabel(it.getDayOfWeek()));
        v.setPlanDate(it.getPlanDate());
        v.setItemType(it.getItemType());
        v.setItemLabel(TrainPlanGenerator.itemLabel(it.getItemType()));
        v.setTargetDistanceM(it.getTargetDistanceM());
        v.setTargetDurationS(it.getTargetDurationS());
        v.setTargetPaceMin(it.getTargetPaceMin());
        v.setTargetPaceMax(it.getTargetPaceMax());
        if (it.getTargetPaceMin() != null && it.getTargetPaceMax() != null) {
            v.setPaceRange(pace(it.getTargetPaceMin()) + " - " + pace(it.getTargetPaceMax()));
        }
        v.setNote(it.getNote());
        v.setStatus(it.getStatus());
        v.setMatchedRecordId(it.getMatchedRecordId());
        v.setMatchScore(it.getMatchScore());
        return v;
    }

    private String pace(int secPerKm) {
        return String.format("%d'%02d\"", secPerKm / 60, secPerKm % 60);
    }

    private List<TrainPlanDetailVO.WeekSummary> weekSummaries(TrainPlan p, List<TrainPlanItem> items) {
        List<TrainPlanDetailVO.WeekSummary> weeks = new ArrayList<>();
        int total = p.getWeeks() == null ? 1 : p.getWeeks();
        for (int w = 1; w <= total; w++) {
            TrainPlanDetailVO.WeekSummary ws = new TrainPlanDetailVO.WeekSummary();
            ws.setWeekIndex(w);
            String phase = TrainPlanGenerator.phaseOf(w, total);
            ws.setPhase(phase);
            ws.setPhaseLabel(TrainPlanGenerator.phaseLabel(phase));
            LocalDate ws0 = p.getStartDate().plusDays((long) (w - 1) * 7);
            ws.setDateRange(ws0 + " ~ " + ws0.plusDays(6));
            long meters = 0;
            int runItems = 0;
            int done = 0;
            int skipped = 0;
            for (TrainPlanItem it : items) {
                if (it.getWeekIndex() == null || it.getWeekIndex() != w) {
                    continue;
                }
                boolean isRun = !"REST".equals(it.getItemType()) && !"STRENGTH".equals(it.getItemType());
                if (it.getTargetDistanceM() != null) {
                    meters += it.getTargetDistanceM();
                }
                if (isRun) {
                    runItems++;
                    if (it.getStatus() != null && it.getStatus() == 1) {
                        done++;
                    }
                    if (it.getStatus() != null && it.getStatus() == 2) {
                        skipped++;
                    }
                }
            }
            ws.setTotalKm(BigDecimal.valueOf(meters).divide(BigDecimal.valueOf(1000), 1, RoundingMode.HALF_UP));
            ws.setRunItems(runItems);
            ws.setDoneItems(done);
            ws.setSkippedItems(skipped);
            weeks.add(ws);
        }
        return weeks;
    }
}
