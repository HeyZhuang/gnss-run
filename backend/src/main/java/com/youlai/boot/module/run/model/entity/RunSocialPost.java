package com.youlai.boot.module.run.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.youlai.boot.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 跑友动态
 */
@EqualsAndHashCode(callSuper = true)
@TableName("run_social_post")
@Data
public class RunSocialPost extends BaseEntity {

    private Long userId;

    /** 动态内容 */
    private String content;

    /** 关联的跑步记录ID（可空） */
    private Long recordId;

    private Integer likeCount;

    private Integer commentCount;

    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
}
