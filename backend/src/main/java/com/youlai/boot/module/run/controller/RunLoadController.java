package com.youlai.boot.module.run.controller;

import com.youlai.boot.common.result.Result;
import com.youlai.boot.module.run.model.vo.RunLoadVO;
import com.youlai.boot.module.run.service.RunLoadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "跑步-训练负荷")
@RestController
@RequestMapping("/api/v1/run/load")
@RequiredArgsConstructor
public class RunLoadController {

    private final RunLoadService loadService;

    @Operation(summary = "训练负荷曲线 TRIMP/CTL/ATL/TSB")
    @GetMapping
    public Result<RunLoadVO> load(@RequestParam(defaultValue = "90") Integer days) {
        return Result.success(loadService.load(days));
    }
}
