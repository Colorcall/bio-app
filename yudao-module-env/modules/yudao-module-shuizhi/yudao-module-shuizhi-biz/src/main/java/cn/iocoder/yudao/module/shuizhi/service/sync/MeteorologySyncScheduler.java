package cn.iocoder.yudao.module.shuizhi.service.sync;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.YearMonth;

@Component
public class MeteorologySyncScheduler {

    @Value("${external.monitor.api.meteorology.enabled:true}")
    private boolean meteorologyEnabled;

    @Resource
    private ExternalApiSyncService externalApiSyncService;

    @Scheduled(cron = "${external.monitor.api.meteorology.cron:0 10 2 1 * ?}")
    public void syncMonthly() {
        if (!meteorologyEnabled) return;
        YearMonth prev = YearMonth.now().minusMonths(1);
        LocalDateTime start = prev.atDay(1).atStartOfDay();
        LocalDateTime end = prev.atEndOfMonth().atTime(23, 59, 59);
        externalApiSyncService.syncMeteorology(start, end);
    }
}
