package cn.iocoder.yudao.module.shuizhi.service.sync;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * 统一月度全量同步调度器：按上一个自然月的整月区间依次同步
 * 水质、水文、气象 三类数据。
 */
@Component
public class FullSyncScheduler {

    @Value("${external.monitor.api.full-sync.enabled:true}")
    private boolean enabled;

    @Resource
    private ExternalApiSyncService externalApiSyncService;

    /**
     * 默认每月1日 02:20 触发，可通过 external.monitor.api.full-sync.cron 覆盖
     */
    @Scheduled(cron = "${external.monitor.api.full-sync.cron:0 20 2 1 * ?}")
    public void syncMonthly() {
        if (!enabled) {
            return;
        }
        YearMonth prev = YearMonth.now().minusMonths(1);
        LocalDateTime start = prev.atDay(1).atStartOfDay();
        LocalDateTime end = prev.atEndOfMonth().atTime(23, 59, 59);
        externalApiSyncService.performFullSync(start, end);
    }
}
