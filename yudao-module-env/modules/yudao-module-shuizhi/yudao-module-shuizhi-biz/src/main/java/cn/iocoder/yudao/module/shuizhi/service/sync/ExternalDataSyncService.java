package cn.iocoder.yudao.module.shuizhi.service.sync;

import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 外部数据同步服务接口
 * 用于从外部监测系统同步水质和水文数据
 */
public interface ExternalDataSyncService {

    /**
     * 同步水质监测数据
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 同步的记录数量
     */
    int syncWaterQualityData(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 同步水文监测数据
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 同步的记录数量
     */
    int syncHydrologyData(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 从外部数据库获取水质数据
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 水质数据列表
     */
    List<WaterQualityRecordDO> fetchExternalWaterQualityData(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 从外部数据库获取水文数据
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 水文数据列表
     */
    List<HydrologyRecordDO> fetchExternalHydrologyData(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 执行完整数据同步
     * @return 同步结果信息
     */
    String performFullSync();

    /**
     * 执行增量数据同步
     * @return 同步结果信息
     */
    String performIncrementalSync();
}
