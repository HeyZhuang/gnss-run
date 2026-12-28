package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动态评论
 */
@EqualsAndHashCode(callSuper = true)
@TableName("run_social_comment")
@Data
public class RunSocialComment extends BaseEntity {

    private Long postId;

    private Long userId;

    private String content;
}
