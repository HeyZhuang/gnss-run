package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "跑步记录列表项")
@Data
public class RunRecordVO {

    private Long id;
    private String source;
    private String title;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationS;
    private Integer distanceM;
    private Integer avgHr;
    private Integer maxHr;
    private Integer calories;
    private Integer elevationGain;
    private Integer hasGps;

    @Schema(description = "平均配速(秒/公里)")
    private Integer avgPace;

    @Schema(description = "训练负荷 TRIMP")
    private Double trimp;
}
