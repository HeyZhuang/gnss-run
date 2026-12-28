package com.youlai.boot.module.run.service;

import com.youlai.boot.module.run.model.form.RunProfileForm;
import com.youlai.boot.module.run.model.vo.RunProfileVO;

public interface RunProfileService {

    /** 当前登录用户的跑者画像（含心率区间、BMI、周跑量） */
    RunProfileVO getProfile();

    /** 保存/更新跑者画像 */
    RunProfileVO saveProfile(RunProfileForm form);

    /** 取当前用户生效的心率参数: [maxHr, restHr] */
    int[] hrParams();
}
