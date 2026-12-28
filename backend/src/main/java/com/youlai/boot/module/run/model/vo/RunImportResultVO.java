package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "导入结果")
@Data
public class RunImportResultVO {

    private Long recordId;
    private String title;
    private Integer distanceM;
    private Integer durationS;
    private Integer avgPace;
    private Integer avgHr;
    private Integer maxHr;
    private Integer hasGps;
    private Integer pointCount;
    private Integer splitCount;
    private Long costMs;
    private String message;
}
