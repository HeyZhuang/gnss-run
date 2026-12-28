package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "动态评论")
@Data
public class SocialCommentVO {

    private Long id;
    private Long postId;
    private Long userId;
    private String nickname;
    private String avatar;
    private String content;
    private Boolean mine;
    private LocalDateTime createTime;
}
