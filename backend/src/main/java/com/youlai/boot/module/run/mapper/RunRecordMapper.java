package com.youlai.boot.module.run.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.youlai.boot.module.run.model.entity.RunRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RunRecordMapper extends BaseMapper<RunRecord> {
}
