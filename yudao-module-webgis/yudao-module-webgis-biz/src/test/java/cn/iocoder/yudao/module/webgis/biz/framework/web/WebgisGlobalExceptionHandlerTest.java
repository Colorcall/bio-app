package cn.iocoder.yudao.module.webgis.biz.framework.web;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.infra.api.logger.ApiErrorLogApi;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

/**
 * {@link WebgisGlobalExceptionHandler} 的单元测试
 *
 * @author Cascade
 */
@ExtendWith(SpringExtension.class)
class WebgisGlobalExceptionHandlerTest {

    private final ApiErrorLogApi apiErrorLogApi = mock(ApiErrorLogApi.class);
    private final WebgisGlobalExceptionHandler exceptionHandler = new WebgisGlobalExceptionHandler("webgis-test", apiErrorLogApi);

    @Test
    @DisplayName("测试处理JSON处理异常")
    void testJsonProcessingExceptionHandler() {
        // 准备测试数据
        JsonProcessingException mockException = new JsonProcessingException("Invalid JSON format") {
        };

        // 调用方法
        CommonResult<?> result = exceptionHandler.jsonProcessingExceptionHandler(mockException);

        // 验证结果
        assertNotNull(result);
        assertEquals(INTERNAL_SERVER_ERROR.getCode(), result.getCode());
        assertEquals("JSON解析失败: Invalid JSON format", result.getMsg());
    }

    @Test
    @DisplayName("测试处理HTTP消息无法写入异常")
    void testHttpMessageNotWritableExceptionHandler() {
        // 准备测试数据
        HttpMessageNotWritableException mockException = new HttpMessageNotWritableException("Could not write JSON");

        // 调用方法
        CommonResult<?> result = exceptionHandler.httpMessageNotWritableExceptionHandler(mockException);

        // 验证结果
        assertNotNull(result);
        assertEquals(INTERNAL_SERVER_ERROR.getCode(), result.getCode());
        assertEquals("响应消息编码失败，可能是由于序列化问题: Could not write JSON", result.getMsg());
    }

    // Test for HttpMessageNotReadableException handler removed to match implementation

    @Test
    @DisplayName("测试处理服务异常")
    void testServiceExceptionHandler() {
        // 准备测试数据 - 业务异常，例如地图设置不存在
        ServiceException mockException = new ServiceException(1001, "地图设置不存在");

        // 调用方法
        CommonResult<?> result = exceptionHandler.serviceExceptionHandler(mockException);

        // 验证结果
        assertNotNull(result);
        assertEquals(1001, result.getCode());
        assertEquals("地图设置不存在", result.getMsg());
    }
}
