package com.youlai.boot.module.run.util;

import lombok.Data;

/**
 * 原始采样点（解析结果，尚未清洗）
 */
@Data
public class RawPoint {

    /** 采样时间（UTC 时间戳，毫秒） */
    private Long ts;

    private Double lat;
    private Double lng;
    private Double ele;
    private Integer hr;
    private Integer cadence;
    private Double speed;
}
