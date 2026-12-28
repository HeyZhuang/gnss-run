package com.youlai.boot.module.run.service;

import com.youlai.boot.common.result.PageResult;
import com.youlai.boot.module.run.model.query.RunRecordQuery;
import com.youlai.boot.module.run.model.vo.AppleHealthImportVO;
import com.youlai.boot.module.run.model.vo.RunImportResultVO;
import com.youlai.boot.module.run.model.vo.RunRecordDetailVO;
import com.youlai.boot.module.run.model.vo.RunRecordVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 跑步训练服务
 */
public interface RunService {

    /**
     * 导入 GPX 轨迹文件（解析 → 清洗 → 分段 → 入库）
     */
    RunImportResultVO importGpx(MultipartFile file);

    /**
     * 导入 Apple 健康导出包（export.zip），解析最近 limit 次跑步
     */
    AppleHealthImportVO importAppleHealth(MultipartFile file, int limit);

    /**
     * 跑步记录分页
     */
    PageResult<RunRecordVO> getRecordPage(RunRecordQuery query);

    /**
     * 跑步记录详情（含轨迹点与公里分段）
     */
    RunRecordDetailVO getRecordDetail(Long id);

    /**
     * 删除跑步记录
     */
    boolean deleteRecord(Long id);
}
