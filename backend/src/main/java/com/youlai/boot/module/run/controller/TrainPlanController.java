package com.youlai.boot.module.run.controller;

import com.youlai.boot.common.result.Result;
import com.youlai.boot.module.run.model.form.TrainPlanForm;
import com.youlai.boot.module.run.model.vo.TrainPlanDetailVO;
import com.youlai.boot.module.run.model.vo.TrainPlanItemVO;
import com.youlai.boot.module.run.model.vo.TrainPlanVO;
import com.youlai.boot.module.run.service.TrainPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "跑步-训练计划")
@RestController
@RequestMapping("/api/v1/run/plans")
@RequiredArgsConstructor
public class TrainPlanController {

    private final TrainPlanService planService;

    @Operation(summary = "计划列表")
    @GetMapping
    public Result<List<TrainPlanVO>> list() {
        return Result.success(planService.list());
    }

    @Operation(summary = "计划详情")
    @GetMapping("/{id}")
    public Result<TrainPlanDetailVO> detail(@PathVariable Long id) {
        return Result.success(planService.detail(id));
    }

    @Operation(summary = "新建周期化训练计划（自动生成课表）")
    @PostMapping
    public Result<TrainPlanDetailVO> create(@RequestBody TrainPlanForm form) {
        return Result.success(planService.create(form));
    }

    @Operation(summary = "修改计划（名称/说明/状态）")
    @PutMapping("/{id}")
    public Result<TrainPlanDetailVO> update(@PathVariable Long id, @RequestBody TrainPlanForm form) {
        return Result.success(planService.update(id, form));
    }

    @Operation(summary = "删除计划")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        planService.delete(id);
        return Result.success();
    }

    @Operation(summary = "开始计划")
    @PostMapping("/{id}/start")
    public Result<TrainPlanDetailVO> start(@PathVariable Long id) {
        return Result.success(planService.start(id));
    }

    @Operation(summary = "标记条目完成/跳过")
    @PutMapping("/items/{itemId}")
    public Result<TrainPlanItemVO> updateItem(@PathVariable Long itemId, @RequestParam Integer status) {
        return Result.success(planService.updateItemStatus(itemId, status));
    }

    @Operation(summary = "自动匹配跑步记录到计划条目")
    @PostMapping("/{id}/auto-match")
    public Result<Integer> autoMatch(@PathVariable Long id) {
        return Result.success(planService.autoMatch(id));
    }
}
