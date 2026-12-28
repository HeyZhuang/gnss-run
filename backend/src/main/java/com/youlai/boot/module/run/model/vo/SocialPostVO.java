package com.youlai.boot.module.run.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "跑友动态")
@Data
public class SocialPostVO {

    private Long id;
    private Long userId;
    private String nickname;
    private String avatar;
    private String content;
    private Long recordId;
    private Integer likeCount;
    private Integer commentCount;
    private Boolean liked;
    private Boolean mine;
    private LocalDateTime createTime;

    @Schema(description = "关联的跑步记录（数据卡片）")
    private RunRecordVO record;

    private List<SocialCommentVO> comments;
}
