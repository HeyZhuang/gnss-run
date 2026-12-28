package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 轨迹与心率采样点实体
 */
@TableName("run_point")
@Data
public class RunPoint {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 跑步记录ID */
    private Long recordId;

    /** 序号 */
    private Integer seq;

    /** 采样时间 */
    private LocalDateTime ts;

    /** 纬度 */
    private BigDecimal lat;

    /** 经度 */
    private BigDecimal lng;

    /** 海拔(米) */
    private BigDecimal ele;

    /** 心率 */
    private Integer hr;

    /** 速度(m/s) */
    private BigDecimal speed;

    /** 步频 */
    private Integer cadence;
}
