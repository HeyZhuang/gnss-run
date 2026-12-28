package com.youlai.boot.module.run.model.form;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

@Schema(description = "训练计划表单")
@Data
public class TrainPlanForm {

    private String name;

    @Schema(description = "目标: 5K/10K/HM/FM")
    private String goalType;

    @Schema(description = "周期(周)，2-24")
    private Integer weeks;

    private LocalDate startDate;

    private String description;

    @Schema(description = "状态 0草稿 1进行中 2已完成 3已中止")
    private Integer status;
}
