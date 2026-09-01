package cn.iocoder.yudao.module.webgis.biz.controller.admin.monitor;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.webgis.biz.framework.metrics.WebGISMetrics;
import cn.iocoder.yudao.module.webgis.biz.service.geoserver.GeoServerClientImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * WebGIS 监控 Controller
 * 
 * <p>提供 WebGIS 模块的健康检查、性能指标和运行状态接口
 * 
 * @author Cascade
 */
@Tag(name = "WebGIS 监控接口")
@RestController
@RequestMapping("/webgis/monitor")
@Slf4j
public class WebGISMonitorController {

    @Resource
    private WebGISMetrics webGISMetrics;
    
    @Resource
    private GeoServerClientImpl geoServerClient;

    /**
     * 获取 WebGIS 模块健康状态
     */
    @GetMapping("/health")
    @Operation(summary = "WebGIS 健康检查")
    public CommonResult<Map<String, Object>> health() {
        Map<String, Object> healthInfo = new HashMap<>();
        
        // 基本状态
        healthInfo.put("status", "UP");
        healthInfo.put("module", "webgis");
        healthInfo.put("timestamp", System.currentTimeMillis());
        
        // GeoServer 连接池状态
        healthInfo.put("geoserverPoolStats", geoServerClient.getPoolStats());
        
        // 缓存状态
        healthInfo.put("cacheHitRate", String.format("%.2f%%", webGISMetrics.getCacheHitRate()));
        
        return success(healthInfo);
    }

    /**
     * 获取 WebGIS 性能指标摘要
     */
    @GetMapping("/metrics")
    @Operation(summary = "WebGIS 指标摘要")
    public CommonResult<Map<String, Object>> metrics() {
        Map<String, Object> metricsInfo = new HashMap<>();
        
        // 模块信息
        metricsInfo.put("module", "webgis");
        metricsInfo.put("timestamp", System.currentTimeMillis());
        
        // 指标摘要（文本格式）
        metricsInfo.put("summary", webGISMetrics.getMetricsSummary());
        
        // 缓存指标
        metricsInfo.put("cacheHitRate", webGISMetrics.getCacheHitRate());
        
        // GeoServer 连接池
        metricsInfo.put("geoserverPoolStats", geoServerClient.getPoolStats());
        
        return success(metricsInfo);
    }

    /**
     * 获取 GeoServer 连接池详细状态
     */
    @GetMapping("/geoserver-pool")
    @Operation(summary = "GeoServer 连接池状态")
    public CommonResult<Map<String, Object>> geoserverPoolStatus() {
        Map<String, Object> poolInfo = new HashMap<>();
        
        poolInfo.put("status", "UP");
        poolInfo.put("poolStats", geoServerClient.getPoolStats());
        poolInfo.put("timestamp", System.currentTimeMillis());
        
        return success(poolInfo);
    }

    /**
     * 获取缓存状态
     */
    @GetMapping("/cache")
    @Operation(summary = "缓存状态")
    public CommonResult<Map<String, Object>> cacheStatus() {
        Map<String, Object> cacheInfo = new HashMap<>();
        
        cacheInfo.put("hitRate", webGISMetrics.getCacheHitRate());
        cacheInfo.put("hitRateFormatted", String.format("%.2f%%", webGISMetrics.getCacheHitRate()));
        cacheInfo.put("timestamp", System.currentTimeMillis());
        
        return success(cacheInfo);
    }
}
