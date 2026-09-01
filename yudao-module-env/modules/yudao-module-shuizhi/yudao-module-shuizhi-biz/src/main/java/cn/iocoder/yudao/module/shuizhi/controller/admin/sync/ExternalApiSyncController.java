package cn.iocoder.yudao.module.shuizhi.controller.admin.sync;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.shuizhi.service.sync.ExternalApiSyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "外部HTTP API同步管理")
@RestController
@RequestMapping("/shuizhi/external-api-sync")
@Validated
@Slf4j
public class ExternalApiSyncController {

    @Resource
    private ExternalApiSyncService externalApiSyncService;

    @PostMapping("/water-quality")
    @Operation(summary = "通过HTTP API同步水质监测数据")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:sync')")
    public CommonResult<Integer> syncWaterQuality(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        log.info("HTTP API 同步水质，范围: {} - {}", startTime, endTime);
        int count = externalApiSyncService.syncWaterQuality(startTime, endTime);
        return success(count);
    }

    @PostMapping("/hydrology")
    @Operation(summary = "通过HTTP API同步水文监测数据")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:sync')")
    public CommonResult<Integer> syncHydrology(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        log.info("HTTP API 同步水文，范围: {} - {}", startTime, endTime);
        int count = externalApiSyncService.syncHydrology(startTime, endTime);
        return success(count);
    }

    @PostMapping("/meteorology")
    @Operation(summary = "通过HTTP API同步气象监测数据（多站点：抓吉/四合）")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:sync')")
    public CommonResult<Integer> syncMeteorology(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        log.info("HTTP API 同步气象（抓吉/四合），范围: {} - {}", startTime, endTime);
        int count = externalApiSyncService.syncMeteorology(startTime, endTime);
        return success(count);
    }

    @PostMapping("/full-sync")
    @Operation(summary = "通过HTTP API执行完整同步（按时间范围）")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:full-sync')")
    public CommonResult<String> performFullSync(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        log.info("HTTP API 完整同步，范围: {} - {}", startTime, endTime);
        String res = externalApiSyncService.performFullSync(startTime, endTime);
        return success(res);
    }
}
