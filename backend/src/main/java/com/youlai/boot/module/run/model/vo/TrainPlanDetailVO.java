package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "训练计划详情（含分周汇总）")
@Data
public class TrainPlanDetailVO {

    private TrainPlanVO plan;

    private List<TrainPlanItemVO> items;

    private List<WeekSummary> weeks;

    @Schema(description = "每周汇总")
    @Data
    public static class WeekSummary {
        private Integer weekIndex;
        private String phase;
        private String phaseLabel;
        private String dateRange;
        private BigDecimal totalKm;
        private Integer runItems;
        private Integer doneItems;
        private Integer skippedItems;
    }
}
