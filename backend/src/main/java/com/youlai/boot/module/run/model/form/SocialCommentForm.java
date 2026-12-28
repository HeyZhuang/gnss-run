package com.youlai.boot.module.run.model.form;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "发表评论")
@Data
public class SocialCommentForm {

    private String content;
}
