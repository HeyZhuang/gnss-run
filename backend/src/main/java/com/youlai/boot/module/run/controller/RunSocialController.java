package com.youlai.boot.module.run.controller;

import com.youlai.boot.common.result.PageResult;
import com.youlai.boot.common.result.Result;
import com.youlai.boot.module.run.model.form.SocialCommentForm;
import com.youlai.boot.module.run.model.form.SocialPostForm;
import com.youlai.boot.module.run.model.vo.RunnerVO;
import com.youlai.boot.module.run.model.vo.SocialCommentVO;
import com.youlai.boot.module.run.model.vo.SocialPostVO;
import com.youlai.boot.module.run.service.RunSocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "跑步-跑友社交")
@RestController
@RequestMapping("/api/v1/run/social")
@RequiredArgsConstructor
public class RunSocialController {

    private final RunSocialService socialService;

    @Operation(summary = "动态流（scope=all/following/mine）")
    @GetMapping("/feed")
    public PageResult<SocialPostVO> feed(@RequestParam(defaultValue = "1") int pageNum,
                                         @RequestParam(defaultValue = "10") int pageSize,
                                         @RequestParam(defaultValue = "all") String scope) {
        return socialService.feed(pageNum, pageSize, scope);
    }

    @Operation(summary = "发布动态")
    @PostMapping("/posts")
    public Result<SocialPostVO> create(@RequestBody SocialPostForm form) {
        return Result.success(socialService.createPost(form));
    }

    @Operation(summary = "删除动态")
    @DeleteMapping("/posts/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        socialService.deletePost(id);
        return Result.success();
    }

    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/posts/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        return Result.success(socialService.toggleLike(id));
    }

    @Operation(summary = "评论列表")
    @GetMapping("/posts/{id}/comments")
    public Result<List<SocialCommentVO>> comments(@PathVariable Long id) {
        return Result.success(socialService.comments(id));
    }

    @Operation(summary = "发表评论")
    @PostMapping("/posts/{id}/comments")
    public Result<SocialCommentVO> addComment(@PathVariable Long id, @RequestBody SocialCommentForm form) {
        return Result.success(socialService.addComment(id, form));
    }

    @Operation(summary = "跑友榜")
    @GetMapping("/runners")
    public Result<List<RunnerVO>> runners() {
        return Result.success(socialService.runners());
    }

    @Operation(summary = "关注/取消关注")
    @PostMapping("/runners/{userId}/follow")
    public Result<Map<String, Object>> follow(@PathVariable Long userId) {
        return Result.success(socialService.toggleFollow(userId));
    }
}
