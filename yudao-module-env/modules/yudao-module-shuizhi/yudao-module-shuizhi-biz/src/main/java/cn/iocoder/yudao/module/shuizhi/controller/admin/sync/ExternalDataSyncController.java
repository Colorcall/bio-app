package cn.iocoder.yudao.module.shuizhi.controller.admin.sync;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.shuizhi.service.sync.ExternalDataSyncService;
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

/**
 * 外部数据同步管理控制器
 */
@Tag(name = "外部数据同步管理")
@RestController
@RequestMapping("/shuizhi/external-sync")
@Validated
@Slf4j
public class ExternalDataSyncController {

    @Resource
    private ExternalDataSyncService externalDataSyncService;

    @PostMapping("/water-quality")
    @Operation(summary = "手动同步水质监测数据")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:sync')")
    public CommonResult<Integer> syncWaterQualityData(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        
        log.info("手动同步水质数据请求，时间范围：{} - {}", startTime, endTime);
        int count = externalDataSyncService.syncWaterQualityData(startTime, endTime);
        return success(count);
    }

    @PostMapping("/hydrology")
    @Operation(summary = "手动同步水文监测数据")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:sync')")
    public CommonResult<Integer> syncHydrologyData(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        
        log.info("手动同步水文数据请求，时间范围：{} - {}", startTime, endTime);
        int count = externalDataSyncService.syncHydrologyData(startTime, endTime);
        return success(count);
    }

    @PostMapping("/full-sync")
    @Operation(summary = "执行完整数据同步")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:full-sync')")
    public CommonResult<String> performFullSync() {
        log.info("执行完整数据同步请求");
        String result = externalDataSyncService.performFullSync();
        return success(result);
    }

    @PostMapping("/incremental-sync")
    @Operation(summary = "执行增量数据同步")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:incremental-sync')")
    public CommonResult<String> performIncrementalSync() {
        log.info("执行增量数据同步请求");
        String result = externalDataSyncService.performIncrementalSync();
        return success(result);
    }

    @GetMapping("/test-connection")
    @Operation(summary = "测试外部数据库连接")
    @PreAuthorize("@ss.hasPermission('shuizhi:external-sync:test')")
    public CommonResult<String> testConnection() {
        log.info("测试外部数据库连接");
        
        try {
            // 尝试获取最近1小时的数据来测试连接
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusHours(1);
            
            externalDataSyncService.fetchExternalWaterQualityData(startTime, endTime);
            externalDataSyncService.fetchExternalHydrologyData(startTime, endTime);
            
            return success("外部数据库连接正常");
        } catch (Exception e) {
            log.error("外部数据库连接测试失败", e);
            return success("外部数据库连接失败: " + e.getMessage());
        }
    }
}
