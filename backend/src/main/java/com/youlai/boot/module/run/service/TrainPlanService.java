package com.youlai.boot.module.run.service;

import com.youlai.boot.module.run.model.form.TrainPlanForm;
import com.youlai.boot.module.run.model.vo.TrainPlanDetailVO;
import com.youlai.boot.module.run.model.vo.TrainPlanItemVO;
import com.youlai.boot.module.run.model.vo.TrainPlanVO;

import java.util.List;

public interface TrainPlanService {

    List<TrainPlanVO> list();

    TrainPlanDetailVO detail(Long planId);

    TrainPlanDetailVO create(TrainPlanForm form);

    TrainPlanDetailVO update(Long planId, TrainPlanForm form);

    void delete(Long planId);

    TrainPlanDetailVO start(Long planId);

    TrainPlanItemVO updateItemStatus(Long itemId, Integer status);

    /** 自动把已有跑步记录匹配到计划条目，返回匹配条数 */
    int autoMatch(Long planId);
}
