package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Schema(description = "跑步记录详情（含轨迹与分段）")
@Data
public class RunRecordDetailVO {

    private RunRecordVO record;

    @Schema(description = "轨迹点（已清洗平滑）")
    private List<RunPointVO> points;

    @Schema(description = "公里分段")
    private List<RunSplitVO> splits;

    @Schema(description = "心率区间时长(秒) key=区间1-5")
    private Map<Integer, Integer> zoneSeconds;

    @Schema(description = "最大心率(计算用)")
    private Integer maxHrSetting;

    @Schema(description = "静息心率(计算用)")
    private Integer restingHrSetting;
}
