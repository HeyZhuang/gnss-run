package com.youlai.boot.module.run.service;

import com.youlai.boot.module.run.model.vo.RunLoadVO;

public interface RunLoadService {

    /** 训练负荷曲线（TRIMP / CTL / ATL / TSB） */
    RunLoadVO load(int days);
}
