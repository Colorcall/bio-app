package cn.iocoder.yudao.module.webgis.biz.controller.admin.map;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.test.core.ut.BaseMockitoUnitTest;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingUpdateReqVO;
import cn.iocoder.yudao.module.webgis.biz.service.map.MapSettingService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@link MapSettingController} 的单元测试
 *
 * 特别注意多租户场景的测试
 * 
 * @author Cascade
 */
class MapSettingControllerTest extends BaseMockitoUnitTest {

    @InjectMocks
    private MapSettingController mapSettingController;

    @Mock
    private MapSettingService mapSettingService;

    @Test
    void testCreateMapSetting_Success() throws Exception {
        // 准备参数
        MapSettingCreateReqVO reqVO = new MapSettingCreateReqVO();
        reqVO.setName("测试地图");
        reqVO.setCenterLongitude(116.3);
        reqVO.setCenterLatitude(39.9);
        reqVO.setZoomLevel(10);
        reqVO.setBasemapType("streets");
        reqVO.setEnabled(true);
        
        // Mock 服务方法
        when(mapSettingService.createMapSetting(any())).thenReturn(1L);
        
        // 调用接口，并断言结果
        CommonResult<Long> result = mapSettingController.createMapSetting(reqVO);
        
        // 验证结果
        assertEquals(1L, result.getData());
    }

    @Test
    void testGetMapSetting_Success() throws Exception {
        // 准备参数
        Long id = 1L;
        
        // Mock 服务方法
        MapSettingRespVO respVO = new MapSettingRespVO();
        respVO.setId(id);
        respVO.setName("测试地图");
        respVO.setCenterLongitude(116.3);
        respVO.setCenterLatitude(39.9);
        respVO.setZoomLevel(10);
        respVO.setBasemapType("streets");
        respVO.setEnabled(true);
        respVO.setCreateTime(LocalDateTime.now());
        
        when(mapSettingService.getMapSetting(eq(id))).thenReturn(respVO);
        
        // 调用接口，并断言结果
        CommonResult<MapSettingRespVO> result = mapSettingController.getMapSetting(id);
        
        // 验证结果
        assertEquals(id, result.getData().getId());
        assertEquals("测试地图", result.getData().getName());
    }

    @Test
    void testGetMapSettingPage_Success() throws Exception {
        // 准备参数
        MapSettingPageReqVO pageReqVO = new MapSettingPageReqVO();
        
        // Mock 服务方法
        PageResult<MapSettingRespVO> pageResult = new PageResult<>();
        List<MapSettingRespVO> list = new ArrayList<>();
        MapSettingRespVO respVO = new MapSettingRespVO();
        respVO.setId(1L);
        respVO.setName("测试地图");
        respVO.setCenterLongitude(116.3);
        respVO.setCenterLatitude(39.9);
        respVO.setZoomLevel(10);
        respVO.setBasemapType("streets");
        respVO.setEnabled(true);
        respVO.setCreateTime(LocalDateTime.now());
        list.add(respVO);
        pageResult.setList(list);
        pageResult.setTotal(1L);
        
        when(mapSettingService.getMapSettingPage(any())).thenReturn(pageResult);
        
        // 调用接口，并断言结果
        CommonResult<PageResult<MapSettingRespVO>> result = mapSettingController.getMapSettingPage(pageReqVO);
        
        // 验证结果
        assertEquals(1, result.getData().getList().size());
        assertEquals(1L, result.getData().getTotal());
    }
    
    // 辅助方法
    private static void assertEquals(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected: " + expected + ", but was: " + actual);
        }
    }
}
