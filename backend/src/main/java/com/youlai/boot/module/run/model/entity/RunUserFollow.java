package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 跑友关注关系
 */
@EqualsAndHashCode(callSuper = true)
@TableName("run_user_follow")
@Data
public class RunUserFollow extends BaseEntity {

    /** 关注者 */
    private Long userId;

    /** 被关注者 */
    private Long followUserId;
}
