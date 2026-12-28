package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "跑者画像")
@Data
public class RunProfileVO {

    private Long userId;
    private String nickname;
    private String avatar;

    private Integer gender;
    private LocalDate birthDate;
    private Integer heightCm;
    private BigDecimal weightKg;
    private Integer maxHr;
    private Integer restingHr;
    private BigDecimal weeklyGoalKm;

    @Schema(description = "年龄")
    private Integer age;

    @Schema(description = "按年龄估算的最大心率")
    private Integer hrMaxEstimated;

    @Schema(description = "实际生效的最大心率")
    private Integer maxHrEffective;

    @Schema(description = "实际生效的静息心率")
    private Integer restingHrEffective;

    private BigDecimal bmi;

    @Schema(description = "近7天跑量(公里)")
    private BigDecimal weeklyKm;

    @Schema(description = "近7天跑步次数")
    private Integer weeklyRuns;

    @Schema(description = "周目标完成度(%)")
    private Integer weeklyGoalPercent;

    private BigDecimal totalKm;
    private Integer totalRuns;

    private List<HrZoneVO> zones;

    @Schema(description = "心率区间")
    @Data
    public static class HrZoneVO {
        private Integer zone;
        private String name;
        private Integer minHr;
        private Integer maxHr;
        private String range;
        private String desc;
    }
}
