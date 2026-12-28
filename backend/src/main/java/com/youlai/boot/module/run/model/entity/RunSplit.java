package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 公里分段实体
 */
@TableName("run_split")
@Data
public class RunSplit {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 跑步记录ID */
    private Long recordId;

    /** 第几公里（从1开始） */
    private Integer kmIndex;

    /** 本段距离(米) */
    private Integer distanceM;

    /** 本段用时(秒) */
    private Integer durationS;

    /** 配速(秒/公里) */
    private Integer paceSPerKm;

    /** 本段平均心率 */
    private Integer avgHr;

    /** 本段最大心率 */
    private Integer maxHr;

    /** 心率区间 1-5 */
    private Integer hrZone;

    /** 本段爬升(米) */
    private Integer elevationGain;
}
