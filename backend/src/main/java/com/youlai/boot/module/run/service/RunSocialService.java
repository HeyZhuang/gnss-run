package com.youlai.boot.module.run.service;

import com.youlai.boot.common.result.PageResult;
import com.youlai.boot.module.run.model.form.SocialCommentForm;
import com.youlai.boot.module.run.model.form.SocialPostForm;
import com.youlai.boot.module.run.model.vo.RunnerVO;
import com.youlai.boot.module.run.model.vo.SocialCommentVO;
import com.youlai.boot.module.run.model.vo.SocialPostVO;

import java.util.List;
import java.util.Map;

public interface RunSocialService {

    /** 动态流 scope: all/following/mine */
    PageResult<SocialPostVO> feed(int pageNum, int pageSize, String scope);

    SocialPostVO createPost(SocialPostForm form);

    void deletePost(Long postId);

    /** 点赞/取消点赞，返回 liked 与 likeCount */
    Map<String, Object> toggleLike(Long postId);

    List<SocialCommentVO> comments(Long postId);

    SocialCommentVO addComment(Long postId, SocialCommentForm form);

    /** 跑友榜（按本周跑量排序） */
    List<RunnerVO> runners();

    /** 关注/取消关注，返回 following */
    Map<String, Object> toggleFollow(Long userId);
}
