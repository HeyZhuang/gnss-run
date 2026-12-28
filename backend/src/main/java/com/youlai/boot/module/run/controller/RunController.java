package com.youlai.boot.module.run.controller;

import com.youlai.boot.common.result.PageResult;
import com.youlai.boot.common.result.Result;
import com.youlai.boot.module.run.model.query.RunRecordQuery;
import com.youlai.boot.module.run.model.vo.AppleHealthImportVO;
import com.youlai.boot.module.run.model.vo.RunImportResultVO;
import com.youlai.boot.module.run.model.vo.RunRecordDetailVO;
import com.youlai.boot.module.run.model.vo.RunRecordVO;
import com.youlai.boot.module.run.service.RunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 跑步训练接口
 */
@Tag(name = "14.跑步训练接口")
@RestController
@RequestMapping("/api/v1/run")
@RequiredArgsConstructor
public class RunController {

    private final RunService runService;

    @Operation(summary = "导入 GPX 轨迹文件")
    @PostMapping("/import/gpx")
    public Result<RunImportResultVO> importGpx(@RequestParam("file") MultipartFile file) {
        return Result.success(runService.importGpx(file));
    }

    @Operation(summary = "导入 Apple 健康导出包（export.zip）")
    @PostMapping("/import/apple-health")
    public Result<AppleHealthImportVO> importAppleHealth(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        return Result.success(runService.importAppleHealth(file, limit));
    }

    @Operation(summary = "跑步记录分页列表")
    @GetMapping("/records")
    public PageResult<RunRecordVO> getRecordPage(@Valid RunRecordQuery query) {
        return runService.getRecordPage(query);
    }

    @Operation(summary = "跑步记录详情")
    @GetMapping("/records/{id}")
    public Result<RunRecordDetailVO> getRecordDetail(@PathVariable Long id) {
        return Result.success(runService.getRecordDetail(id));
    }

    @Operation(summary = "删除跑步记录")
    @DeleteMapping("/records/{id}")
    public Result<Boolean> deleteRecord(@PathVariable Long id) {
        return Result.success(runService.deleteRecord(id));
    }
}
