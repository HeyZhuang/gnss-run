package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "训练负荷（TRIMP / CTL / ATL / TSB）")
@Data
public class RunLoadVO {

    private List<LoadPointVO> series;

    @Schema(description = "当前长期负荷 CTL（42天EWMA，体能）")
    private Double ctl;

    @Schema(description = "当前短期负荷 ATL（7天EWMA，疲劳）")
    private Double atl;

    @Schema(description = "训练压力平衡 TSB = CTL - ATL")
    private Double tsb;

    @Schema(description = "状态码: START/FRESH/NEUTRAL/FATIGUE/OVER")
    private String status;

    private String statusText;

    private String advice;

    private Integer days;

    @Schema(description = "近7天 TRIMP 合计")
    private Double weeklyTrimp;

    @Schema(description = "上周 TRIMP 合计")
    private Double prevWeekTrimp;

    @Schema(description = "周负荷变化(%)")
    private Integer weeklyChange;

    @Schema(description = "统计区间内跑步次数")
    private Integer sessions;

    @Schema(description = "单次平均 TRIMP")
    private Double avgTrimp;

    @Schema(description = "单次最大 TRIMP")
    private Double maxTrimp;

    @Data
    public static class LoadPointVO {
        private String date;
        private Double trimp;
        private Double ctl;
        private Double atl;
        private Double tsb;
    }
}
