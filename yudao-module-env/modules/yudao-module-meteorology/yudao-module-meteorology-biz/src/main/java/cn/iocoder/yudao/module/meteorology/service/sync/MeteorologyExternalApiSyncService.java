package cn.iocoder.yudao.module.meteorology.service.sync;

import java.time.LocalDateTime;

/**
 * 气象数据外部API同步服务接口
 */
public interface MeteorologyExternalApiSyncService {

    /**
     * 同步气象数据从外部API
     * 
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 同步的记录数量
     */
    int syncMeteorologyFromExternalApi(LocalDateTime startTime, LocalDateTime endTime);
}
