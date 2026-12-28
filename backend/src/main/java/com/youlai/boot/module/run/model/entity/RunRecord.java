package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 跑步记录实体
 */
@EqualsAndHashCode(callSuper = true)
@TableName("run_record")
@Data
public class RunRecord extends BaseEntity {

    /** 用户ID */
    private Long userId;

    /** 数据来源: APPLE_EXPORT/APPLE_HAE/GPX/FIT/MANUAL */
    private String source;

    /** 外部唯一标识（幂等去重） */
    private String sourceUuid;

    /** 运动类型 */
    private String sportType;

    /** 标题 */
    private String title;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 时长(秒) */
    private Integer durationS;

    /** 距离(米) */
    private Integer distanceM;

    /** 平均心率 */
    private Integer avgHr;

    /** 最大心率 */
    private Integer maxHr;

    /** 消耗(千卡) */
    private Integer calories;

    /** 累计爬升(米) */
    private Integer elevationGain;

    /** 是否有GPS轨迹 0无 1有 */
    private Integer hasGps;

    /** 原始文件ID */
    private Long rawFileId;

    /** 备注 */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
}
