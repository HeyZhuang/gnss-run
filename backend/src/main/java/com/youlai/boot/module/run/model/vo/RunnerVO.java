package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "跑友")
@Data
public class RunnerVO {

    private Long userId;
    private String nickname;
    private String avatar;

    @Schema(description = "本周跑量(公里)")
    private BigDecimal weekKm;

    private Integer weekRuns;

    @Schema(description = "累计跑量(公里)")
    private BigDecimal totalKm;

    private Integer totalRuns;

    private Boolean following;
    private Boolean mine;
}
