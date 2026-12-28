package com.youlai.boot.module.run.model.form;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "跑者画像表单")
@Data
public class RunProfileForm {

    @Schema(description = "性别 1男 2女 0保密")
    private Integer gender;

    private LocalDate birthDate;

    private Integer heightCm;

    private BigDecimal weightKg;

    @Schema(description = "最大心率(留空按 208-0.7*年龄 估算)")
    private Integer maxHr;

    @Schema(description = "静息心率")
    private Integer restingHr;

    @Schema(description = "周跑量目标(公里)")
    private BigDecimal weeklyGoalKm;
}
