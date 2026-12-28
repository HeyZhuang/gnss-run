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
 * 跑者画像实体（心率区间计算、周目标）
 */
@EqualsAndHashCode(callSuper = true)
@TableName("run_user_profile")
@Data
public class RunUserProfile extends BaseEntity {

    private Long userId;

    /** 性别 1男 2女 */
    private Integer gender;

    private LocalDate birthDate;

    private Integer heightCm;

    private BigDecimal weightKg;

    /** 最大心率 */
    private Integer maxHr;

    /** 静息心率 */
    private Integer restingHr;

    /** 周跑量目标(公里) */
    private BigDecimal weeklyGoalKm;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
}
