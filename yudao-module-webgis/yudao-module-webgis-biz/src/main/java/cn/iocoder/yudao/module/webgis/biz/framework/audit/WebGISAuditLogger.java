package cn.iocoder.yudao.module.webgis.biz.framework.audit;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;

/**
 * WebGIS 审计日志记录器
 * 
 * <p>用于记录安全相关事件，包括：
 * <ul>
 *   <li>租户验证失败</li>
 *   <li>图层访问被拒</li>
 *   <li>数据源访问尝试</li>
 *   <li>GeoServer 代理请求</li>
 * </ul>
 * 
 * @author Cascade
 */
@Component
@Slf4j
public class WebGISAuditLogger {

    /**
     * 记录租户验证失败事件
     */
    public void logTenantValidationFailure(String tenantIdStr, String reason, HttpServletRequest request) {
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        String ip = getClientIp(request);
        
        log.warn("[AUDIT] Tenant validation failed | tenantId={} | reason={} | userId={} | ip={} | uri={}", 
                tenantIdStr, reason, userId, ip, request.getRequestURI());
    }

    /**
     * 记录租户不匹配事件（潜在的越权访问）
     */
    public void logTenantMismatch(Long requestedTenantId, Long actualTenantId, String layerName, HttpServletRequest request) {
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        String ip = getClientIp(request);
        
        log.warn("[AUDIT] Tenant mismatch detected - potential privilege escalation | " +
                 "requestedTenant={} | actualTenant={} | layer={} | userId={} | ip={} | uri={}", 
                 requestedTenantId, actualTenantId, layerName, userId, ip, request.getRequestURI());
    }

    /**
     * 记录图层访问被拒事件
     */
    public void logLayerAccessDenied(String layerName, String reason, HttpServletRequest request) {
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        Long tenantId = TenantContextHolder.getTenantId();
        String ip = getClientIp(request);
        
        log.warn("[AUDIT] Layer access denied | layer={} | reason={} | tenantId={} | userId={} | ip={} | uri={}", 
                layerName, reason, tenantId, userId, ip, request.getRequestURI());
    }

    /**
     * 记录 GeoServer 代理请求（INFO级别，用于审计追踪）
     */
    public void logGeoServerProxyRequest(String serviceType, String layerName, Long datasourceId, HttpServletRequest request) {
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        Long tenantId = TenantContextHolder.getTenantId();
        String ip = getClientIp(request);
        
        log.info("[AUDIT] GeoServer proxy request | service={} | layer={} | datasource={} | tenantId={} | userId={} | ip={}", 
                serviceType, layerName, datasourceId, tenantId, userId, ip);
    }

    /**
     * 记录数据源连接测试事件
     */
    public void logDatasourceConnectionTest(Long datasourceId, String datasourceName, boolean success, HttpServletRequest request) {
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        Long tenantId = TenantContextHolder.getTenantId();
        String ip = getClientIp(request);
        
        if (success) {
            log.info("[AUDIT] Datasource connection test succeeded | id={} | name={} | tenantId={} | userId={} | ip={}", 
                    datasourceId, datasourceName, tenantId, userId, ip);
        } else {
            log.warn("[AUDIT] Datasource connection test failed | id={} | name={} | tenantId={} | userId={} | ip={}", 
                    datasourceId, datasourceName, tenantId, userId, ip);
        }
    }

    /**
     * 记录数据源创建/更新/删除事件
     */
    public void logDatasourceModification(String action, Long datasourceId, String datasourceName, HttpServletRequest request) {
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        Long tenantId = TenantContextHolder.getTenantId();
        String ip = getClientIp(request);
        
        log.info("[AUDIT] Datasource {} | action={} | id={} | name={} | tenantId={} | userId={} | ip={}", 
                action, action, datasourceId, datasourceName, tenantId, userId, ip);
    }

    /**
     * 记录图层创建/更新/删除事件
     */
    public void logLayerModification(String action, Long layerId, String layerName, HttpServletRequest request) {
        Long userId = WebFrameworkUtils.getLoginUserId(request);
        Long tenantId = TenantContextHolder.getTenantId();
        String ip = getClientIp(request);
        
        log.info("[AUDIT] Layer {} | action={} | id={} | name={} | tenantId={} | userId={} | ip={}", 
                action, action, layerId, layerName, tenantId, userId, ip);
    }

    /**
     * 获取客户端真实IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        
        // Handle multiple IPs in X-Forwarded-For
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        
        return ip;
    }
}
