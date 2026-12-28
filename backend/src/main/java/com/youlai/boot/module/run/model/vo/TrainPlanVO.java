package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "训练计划")
@Data
public class TrainPlanVO {

    private Long id;
    private String name;
    private String goalType;
    private String goalLabel;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer weeks;
    private Integer status;
    private String statusLabel;
    private BigDecimal totalDistanceKm;
    private String description;

    private Integer totalItems;
    private Integer runItems;
    private Integer doneItems;
    private Integer skippedItems;
    private Integer progress;
    private Integer currentWeek;

    private List<TrainPlanItemVO> items;
}
