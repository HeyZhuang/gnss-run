package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 周期化训练计划
 */
@EqualsAndHashCode(callSuper = true)
@TableName("train_plan")
@Data
public class TrainPlan extends BaseEntity {

    private Long userId;

    private String name;

    /** 目标: 5K/10K/HM/FM */
    private String goalType;

    private LocalDate startDate;

    private LocalDate endDate;

    /** 周期(周) */
    private Integer weeks;

    private BigDecimal totalDistanceKm;

    /** 状态: 0草稿 1进行中 2已完成 3已中止 */
    private Integer status;

    private String description;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
}
