package cn.iocoder.yudao.module.webgis.biz.framework.metrics;

import io.micrometer.core.instrument.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * WebGIS 模块监控指标
 * 
 * <p>使用 Micrometer 收集以下指标：
 * <ul>
 *   <li>图层访问计数</li>
 *   <li>数据源访问计数</li>
 *   <li>GeoServer 代理请求（成功/失败）</li>
 *   <li>GeoServer 响应时间</li>
 *   <li>缓存命中/未命中</li>
 * </ul>
 * 
 * <p>Prometheus 指标端点: /actuator/prometheus
 * 
 * @author Cascade
 */
@Component
@Slf4j
public class WebGISMetrics {

    private final MeterRegistry meterRegistry;

    // ========== Counters ==========
    
    /** 图层访问计数器 */
    private Counter layerAccessCounter;
    
    /** 数据源访问计数器 */
    private Counter datasourceAccessCounter;
    
    /** GeoServer WMS 请求计数器 */
    private Counter geoserverWmsRequestCounter;
    
    /** GeoServer WFS 请求计数器 */
    private Counter geoserverWfsRequestCounter;
    
    /** GeoServer 请求成功计数器 */
    private Counter geoserverSuccessCounter;
    
    /** GeoServer 请求失败计数器 */
    private Counter geoserverFailureCounter;
    
    /** 安全审计事件计数器 */
    private Counter securityAuditCounter;
    
    // ========== Timers ==========
    
    /** GeoServer 响应时间 */
    private Timer geoserverResponseTimer;
    
    /** 图层查询响应时间 */
    private Timer layerQueryTimer;
    
    /** 数据源查询响应时间 */
    private Timer datasourceQueryTimer;
    
    // ========== Gauges ==========
    
    /** 当前活跃的 GeoServer 连接数（估算） */
    private final AtomicLong activeGeoserverConnections = new AtomicLong(0);
    
    /** 缓存命中数 */
    private final AtomicLong cacheHits = new AtomicLong(0);
    
    /** 缓存未命中数 */
    private final AtomicLong cacheMisses = new AtomicLong(0);

    public WebGISMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @PostConstruct
    public void init() {
        log.info("[WebGISMetrics] Initializing WebGIS monitoring metrics");
        
        // ========== Counters ==========
        
        layerAccessCounter = Counter.builder("webgis.layer.access")
                .description("Number of layer access requests")
                .tag("module", "webgis")
                .register(meterRegistry);
        
        datasourceAccessCounter = Counter.builder("webgis.datasource.access")
                .description("Number of datasource access requests")
                .tag("module", "webgis")
                .register(meterRegistry);
        
        geoserverWmsRequestCounter = Counter.builder("webgis.geoserver.requests")
                .description("Number of GeoServer WMS requests")
                .tag("module", "webgis")
                .tag("service", "wms")
                .register(meterRegistry);
        
        geoserverWfsRequestCounter = Counter.builder("webgis.geoserver.requests")
                .description("Number of GeoServer WFS requests")
                .tag("module", "webgis")
                .tag("service", "wfs")
                .register(meterRegistry);
        
        geoserverSuccessCounter = Counter.builder("webgis.geoserver.result")
                .description("Number of successful GeoServer requests")
                .tag("module", "webgis")
                .tag("result", "success")
                .register(meterRegistry);
        
        geoserverFailureCounter = Counter.builder("webgis.geoserver.result")
                .description("Number of failed GeoServer requests")
                .tag("module", "webgis")
                .tag("result", "failure")
                .register(meterRegistry);
        
        securityAuditCounter = Counter.builder("webgis.security.audit")
                .description("Number of security audit events")
                .tag("module", "webgis")
                .register(meterRegistry);
        
        // ========== Timers ==========
        
        geoserverResponseTimer = Timer.builder("webgis.geoserver.response.time")
                .description("GeoServer response time")
                .tag("module", "webgis")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);
        
        layerQueryTimer = Timer.builder("webgis.layer.query.time")
                .description("Layer query response time")
                .tag("module", "webgis")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);
        
        datasourceQueryTimer = Timer.builder("webgis.datasource.query.time")
                .description("Datasource query response time")
                .tag("module", "webgis")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);
        
        // ========== Gauges ==========
        
        Gauge.builder("webgis.geoserver.connections.active", activeGeoserverConnections, AtomicLong::get)
                .description("Active GeoServer connections")
                .tag("module", "webgis")
                .register(meterRegistry);
        
        Gauge.builder("webgis.cache.hits", cacheHits, AtomicLong::get)
                .description("Cache hit count")
                .tag("module", "webgis")
                .register(meterRegistry);
        
        Gauge.builder("webgis.cache.misses", cacheMisses, AtomicLong::get)
                .description("Cache miss count")
                .tag("module", "webgis")
                .register(meterRegistry);
        
        log.info("[WebGISMetrics] WebGIS monitoring metrics initialized");
    }

    // ========== Counter Methods ==========
    
    /**
     * 记录图层访问
     */
    public void recordLayerAccess() {
        layerAccessCounter.increment();
    }
    
    /**
     * 记录数据源访问
     */
    public void recordDatasourceAccess() {
        datasourceAccessCounter.increment();
    }
    
    /**
     * 记录 GeoServer WMS 请求
     */
    public void recordGeoserverWmsRequest() {
        geoserverWmsRequestCounter.increment();
    }
    
    /**
     * 记录 GeoServer WFS 请求
     */
    public void recordGeoserverWfsRequest() {
        geoserverWfsRequestCounter.increment();
    }
    
    /**
     * 记录 GeoServer 请求成功
     */
    public void recordGeoserverSuccess() {
        geoserverSuccessCounter.increment();
    }
    
    /**
     * 记录 GeoServer 请求失败
     */
    public void recordGeoserverFailure() {
        geoserverFailureCounter.increment();
    }
    
    /**
     * 记录安全审计事件
     */
    public void recordSecurityAuditEvent() {
        securityAuditCounter.increment();
    }
    
    // ========== Timer Methods ==========
    
    /**
     * 记录 GeoServer 响应时间
     * @param durationMs 响应时间（毫秒）
     */
    public void recordGeoserverResponseTime(long durationMs) {
        geoserverResponseTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }
    
    /**
     * 记录图层查询时间
     * @param durationMs 查询时间（毫秒）
     */
    public void recordLayerQueryTime(long durationMs) {
        layerQueryTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }
    
    /**
     * 记录数据源查询时间
     * @param durationMs 查询时间（毫秒）
     */
    public void recordDatasourceQueryTime(long durationMs) {
        datasourceQueryTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }
    
    // ========== Gauge Methods ==========
    
    /**
     * 增加活跃 GeoServer 连接数
     */
    public void incrementActiveConnections() {
        activeGeoserverConnections.incrementAndGet();
    }
    
    /**
     * 减少活跃 GeoServer 连接数
     */
    public void decrementActiveConnections() {
        activeGeoserverConnections.decrementAndGet();
    }
    
    /**
     * 记录缓存命中
     */
    public void recordCacheHit() {
        cacheHits.incrementAndGet();
    }
    
    /**
     * 记录缓存未命中
     */
    public void recordCacheMiss() {
        cacheMisses.incrementAndGet();
    }
    
    // ========== Summary Methods ==========
    
    /**
     * 获取缓存命中率
     * @return 命中率（0-100）
     */
    public double getCacheHitRate() {
        long hits = cacheHits.get();
        long misses = cacheMisses.get();
        long total = hits + misses;
        if (total == 0) {
            return 0.0;
        }
        return (hits * 100.0) / total;
    }
    
    /**
     * 获取指标摘要
     * @return 指标摘要字符串
     */
    public String getMetricsSummary() {
        return String.format(
                "WebGIS Metrics Summary:\n" +
                "  Layer Accesses: %.0f\n" +
                "  Datasource Accesses: %.0f\n" +
                "  GeoServer WMS Requests: %.0f\n" +
                "  GeoServer WFS Requests: %.0f\n" +
                "  GeoServer Success: %.0f\n" +
                "  GeoServer Failures: %.0f\n" +
                "  Security Audits: %.0f\n" +
                "  Active Connections: %d\n" +
                "  Cache Hit Rate: %.2f%%",
                layerAccessCounter.count(),
                datasourceAccessCounter.count(),
                geoserverWmsRequestCounter.count(),
                geoserverWfsRequestCounter.count(),
                geoserverSuccessCounter.count(),
                geoserverFailureCounter.count(),
                securityAuditCounter.count(),
                activeGeoserverConnections.get(),
                getCacheHitRate()
        );
    }
}
