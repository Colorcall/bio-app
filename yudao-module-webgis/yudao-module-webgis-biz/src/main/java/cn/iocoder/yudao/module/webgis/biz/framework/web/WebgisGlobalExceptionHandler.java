package cn.iocoder.yudao.module.webgis.biz.framework.web;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.web.core.handler.GlobalExceptionHandler;
import cn.iocoder.yudao.module.infra.api.logger.ApiErrorLogApi;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.annotation.Resource;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR;

/**
 * WebGIS 模块的全局异常处理器
 * 
 * 主要处理 Controller 层的异常，特别是针对空间数据处理和多租户处理中可能出现的异常
 *
 * @author Cascade
 */
@RestControllerAdvice(basePackages = "cn.iocoder.yudao.module.webgis.biz")
@Slf4j
public class WebgisGlobalExceptionHandler extends GlobalExceptionHandler {
    
    public WebgisGlobalExceptionHandler(@Value("${spring.application.name}") String applicationName,
                                        ApiErrorLogApi apiErrorLogApi) {
        super(applicationName, apiErrorLogApi);
    }

    /**
     * 处理 JSON 解析异常
     */
    @ExceptionHandler(value = JsonProcessingException.class)
    public CommonResult<?> jsonProcessingExceptionHandler(JsonProcessingException ex) {
        log.error("[jsonProcessingExceptionHandler]", ex);
        return CommonResult.error(INTERNAL_SERVER_ERROR.getCode(), 
                "JSON解析失败: " + ex.getMessage());
    }

    /**
     * 处理 HttpMessageNotWritableException 异常，通常是由于序列化问题导致的
     */
    @ExceptionHandler(HttpMessageNotWritableException.class)
    public CommonResult<?> httpMessageNotWritableExceptionHandler(HttpMessageNotWritableException ex) {
        log.error("[httpMessageNotWritableExceptionHandler]", ex);
        return CommonResult.error(INTERNAL_SERVER_ERROR.getCode(), 
                "响应消息编码失败，可能是由于序列化问题: " + ex.getMessage());
    }

    // Removed HttpMessageNotReadableException handler to avoid ambiguity with parent class
    
    /**
     * 处理空间数据相关的异常 - 这里可以针对WebGIS模块特有的异常进行处理
     */
    @ExceptionHandler(value = ServiceException.class)
    public CommonResult<?> serviceExceptionHandler(ServiceException ex) {
        log.error("[serviceExceptionHandler]", ex);
        // 包装为通用的错误结果
        return CommonResult.error(ex.getCode(), ex.getMessage());
    }
}
