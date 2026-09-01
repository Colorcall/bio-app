package cn.iocoder.yudao.module.meteorology.service.sync;

import cn.iocoder.yudao.module.meteorology.service.MeteorologyRecordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Dev-only runner to trigger meteorology backfill sync on application startup.
 * Controlled by properties under external.monitor.api.meteorology.dev-trigger.*
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "external.monitor.api.meteorology.dev-trigger", name = "enabled", havingValue = "true")
public class MeteorologyDevSyncRunner implements ApplicationRunner {

    @Value("${external.monitor.api.meteorology.dev-trigger.start-time:}")
    private String startTimeStr;

    @Value("${external.monitor.api.meteorology.dev-trigger.end-time:}")
    private String endTimeStr;

    @Resource
    private MeteorologyRecordService meteorologyRecordService;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try {
            if (startTimeStr == null || startTimeStr.isEmpty() || endTimeStr == null || endTimeStr.isEmpty()) {
                log.warn("[DevSync] Start or end time is empty. Skipping meteorology sync.");
                return;
            }
            LocalDateTime start = LocalDateTime.parse(startTimeStr, FMT);
            LocalDateTime end = LocalDateTime.parse(endTimeStr, FMT);
            log.info("[DevSync] Starting meteorology sync: {} -> {}", start, end);
            int count = meteorologyRecordService.syncMeteorologyFromExternalApi(start, end);
            log.info("[DevSync] Meteorology sync finished. Insert/Update count={}", count);
        } catch (Exception e) {
            log.error("[DevSync] Meteorology sync failed", e);
        }
    }
}
