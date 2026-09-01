package cn.iocoder.yudao.module.webgis.biz.framework.logger;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * WebGIS 模块序列化监控日志
 * 
 * 通过 AOP 拦截所有 Controller 方法，捕获并记录序列化相关异常
 * 用于生产环境中监控序列化问题
 * 
 * @author Cascade
 */
@Aspect
@Component
@Order(1)
@Slf4j
public class WebGISSerializationLogger {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 定义切入点 - WebGIS 模块的所有 Controller
     */
    @Pointcut("execution(* cn.iocoder.yudao.module.webgis.biz.controller..*.*(..))")
    public void webgisControllerMethods() {}
    
    /**
     * 环绕通知，监控 Controller 方法执行
     * 
     * @param joinPoint 切入点
     * @return 方法返回值
     * @throws Throwable 如果方法执行抛出异常
     */
    @Around("webgisControllerMethods()")
    public Object monitorSerializationExceptions(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().toShortString();
        Long tenantId = TenantContextHolder.getTenantId();
        
        try {
            // 执行原方法
            return joinPoint.proceed();
        } catch (HttpMessageNotReadableException e) {
            // 请求反序列化异常
            logSerializationException("REQUEST_DESERIALIZATION", methodName, tenantId, e);
            throw e;
        } catch (HttpMessageNotWritableException e) {
            // 响应序列化异常
            logSerializationException("RESPONSE_SERIALIZATION", methodName, tenantId, e);
            throw e;
        } catch (JsonProcessingException e) {
            // JSON处理异常
            logSerializationException("JSON_PROCESSING", methodName, tenantId, e);
            throw e;
        } catch (IOException e) {
            // I/O异常
            logSerializationException("IO_EXCEPTION", methodName, tenantId, e);
            throw e;
        } catch (Throwable e) {
            // 检查是否是嵌套的序列化异常
            if (isSerializationRelated(e)) {
                logSerializationException("NESTED_SERIALIZATION", methodName, tenantId, e);
            }
            throw e;
        }
    }
    
    /**
     * 记录序列化异常日志
     * 
     * @param type 异常类型
     * @param methodName 方法名
     * @param tenantId 租户ID
     * @param e 异常
     */
    private void logSerializationException(String type, String methodName, Long tenantId, Throwable e) {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        String tenant = tenantId != null ? tenantId.toString() : "NULL";
        
        log.error("[WEBGIS-SERIALIZATION-ERROR] Type: {}, Method: {}, Tenant: {}, Time: {}, Error: {}, Message: {}",
                type, methodName, tenant, timestamp, e.getClass().getName(), e.getMessage());
        
        log.debug("[WEBGIS-SERIALIZATION-ERROR] Stack trace:", e);
    }
    
    /**
     * 检查异常是否与序列化相关
     * 
     * @param e 异常
     * @return 如果异常与序列化相关则返回true
     */
    private boolean isSerializationRelated(Throwable e) {
        if (e == null) {
            return false;
        }
        
        // 检查异常名称中是否包含序列化相关关键词
        String exceptionName = e.getClass().getName().toLowerCase();
        boolean isRelated = exceptionName.contains("serial") || 
                exceptionName.contains("json") || 
                exceptionName.contains("jackson") ||
                exceptionName.contains("marshal");
        
        // 检查异常消息中是否包含序列化相关关键词
        if (!isRelated && e.getMessage() != null) {
            String message = e.getMessage().toLowerCase();
            isRelated = message.contains("serial") || 
                    message.contains("json") || 
                    message.contains("marshal") ||
                    message.contains("deserial");
        }
        
        // 递归检查嵌套异常
        if (!isRelated && e.getCause() != null && e.getCause() != e) {
            isRelated = isSerializationRelated(e.getCause());
        }
        
        return isRelated;
    }
}
