package cn.iocoder.yudao.module.shuizhi.service.sync;

import java.time.LocalDateTime;

public interface ExternalApiSyncService {
    int syncWaterQuality(LocalDateTime startTime, LocalDateTime endTime);
    int syncHydrology(LocalDateTime startTime, LocalDateTime endTime);
    int syncMeteorology(LocalDateTime startTime, LocalDateTime endTime);
    String performFullSync(LocalDateTime startTime, LocalDateTime endTime);
}
