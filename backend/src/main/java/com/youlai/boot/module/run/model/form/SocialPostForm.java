package com.youlai.boot.module.run.model.form;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "发布动态")
@Data
public class SocialPostForm {

    private String content;

    @Schema(description = "关联跑步记录ID（可空）")
    private Long recordId;
}
