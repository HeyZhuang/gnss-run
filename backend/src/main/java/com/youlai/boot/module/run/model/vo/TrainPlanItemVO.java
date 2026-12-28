package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Schema(description = "训练计划条目")
@Data
public class TrainPlanItemVO {

    private Long id;
    private Integer weekIndex;
    private Integer dayOfWeek;
    private String dayLabel;
    private LocalDate planDate;
    private String itemType;
    private String itemLabel;
    private Integer targetDistanceM;
    private Integer targetDurationS;
    private Integer targetPaceMin;
    private Integer targetPaceMax;
    private String paceRange;
    private String note;
    private Integer status;
    private Long matchedRecordId;
    private Integer matchScore;
}
