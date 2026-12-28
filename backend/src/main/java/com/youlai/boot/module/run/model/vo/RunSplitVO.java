package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "公里分段")
@Data
public class RunSplitVO {

    private Integer kmIndex;
    private Integer distanceM;
    private Integer durationS;
    private Integer paceSPerKm;
    private Integer avgHr;
    private Integer maxHr;
    private Integer hrZone;
    private Integer elevationGain;

    @Schema(description = "配速快慢等级: 1很快 2快 3中 4慢 5很慢（用于地图着色）")
    private Integer paceLevel;
}
