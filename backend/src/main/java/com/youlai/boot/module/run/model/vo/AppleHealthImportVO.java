package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Schema(description = "Apple 健康数据导入结果")
@Data
public class AppleHealthImportVO {

    @Schema(description = "包内跑步 workout 数量（受 limit 限制）")
    private Integer total;

    @Schema(description = "新导入条数")
    private Integer imported;

    @Schema(description = "已存在跳过条数")
    private Integer skipped;

    @Schema(description = "解析失败条数")
    private Integer failed;

    @Schema(description = "带 GPS 轨迹的条数")
    private Integer withGps;

    @Schema(description = "明细")
    private List<RunImportResultVO> records = new ArrayList<>();

    private String message;
}
