package com.youlai.boot.module.run.controller;

import com.youlai.boot.common.result.Result;
import com.youlai.boot.module.run.model.form.RunProfileForm;
import com.youlai.boot.module.run.model.vo.RunProfileVO;
import com.youlai.boot.module.run.service.RunProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "跑步-跑者画像")
@RestController
@RequestMapping("/api/v1/run/profile")
@RequiredArgsConstructor
public class RunProfileController {

    private final RunProfileService profileService;

    @Operation(summary = "获取跑者画像")
    @GetMapping
    public Result<RunProfileVO> get() {
        return Result.success(profileService.getProfile());
    }

    @Operation(summary = "保存跑者画像")
    @PutMapping
    public Result<RunProfileVO> save(@RequestBody RunProfileForm form) {
        return Result.success(profileService.saveProfile(form));
    }
}
