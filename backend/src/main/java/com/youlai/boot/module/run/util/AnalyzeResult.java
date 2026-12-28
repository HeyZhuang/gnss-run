package com.youlai.boot.module.run.util;

import com.youlai.boot.module.run.model.entity.RunPoint;
import com.youlai.boot.module.run.model.entity.RunSplit;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 轨迹分析结果
 */
@Data
public class AnalyzeResult {

    private int distanceM;
    private int durationS;
    private Integer avgHr;
    private Integer maxHr;
    private Integer elevationGain;

    /** 清洗平滑后的轨迹点 */
    private List<RunPoint> points;

    /** 公里分段 */
    private List<RunSplit> splits;

    /** 心率区间时长(秒)，key=区间1-5 */
    private Map<Integer, Integer> zoneSeconds;

    /** 被清洗掉的漂移点数量 */
    private int droppedPoints;
}
