package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动态点赞
 */
@EqualsAndHashCode(callSuper = true)
@TableName("run_social_like")
@Data
public class RunSocialLike extends BaseEntity {

    private Long postId;

    private Long userId;
}
