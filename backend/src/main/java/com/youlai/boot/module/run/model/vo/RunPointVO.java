package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "轨迹采样点")
@Data
public class RunPointVO {

    private Integer seq;
    private LocalDateTime ts;
    private Double lat;
    private Double lng;
    private Double ele;
    private Integer hr;
    private Double speed;
    private Integer cadence;
}
