package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 训练计划条目（每天一项）
 */
@EqualsAndHashCode(callSuper = true)
@TableName("train_plan_item")
@Data
public class TrainPlanItem extends BaseEntity {

    private Long planId;

    private Long userId;

    /** 第几周（从1开始） */
    private Integer weekIndex;

    /** 周几 1-7 */
    private Integer dayOfWeek;

    private LocalDate planDate;

    /** EASY/TEMPO/INTERVAL/LSD/REST/STRENGTH */
    private String itemType;

    private Integer targetDistanceM;

    private Integer targetDurationS;

    /** 目标配速下限(秒/公里，较快) */
    private Integer targetPaceMin;

    /** 目标配速上限(秒/公里，较慢) */
    private Integer targetPaceMax;

    private String note;

    /** 状态: 0待完成 1已完成 2已跳过 */
    private Integer status;

    private Long matchedRecordId;

    private Integer matchScore;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
}
