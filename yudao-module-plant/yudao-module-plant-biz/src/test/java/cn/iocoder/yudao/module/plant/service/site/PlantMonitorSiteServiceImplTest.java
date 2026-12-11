package cn.iocoder.yudao.module.plant.service.site;

import cn.iocoder.yudao.module.plant.controller.admin.site.vo.PlantMonitorSiteImportExcelVO;
import cn.iocoder.yudao.module.plant.controller.admin.site.vo.PlantMonitorSiteImportRespVO;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.module.plant.dal.mysql.monitor.PlantMonitorRecordMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.site.PlantMonitorSiteMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class PlantMonitorSiteServiceImplTest {

    private void setField(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }

    @Test
    public void testGetNextSiteCode_samePlaceContinuesSequence() throws Exception {
        PlantMonitorSiteServiceImpl svc = new PlantMonitorSiteServiceImpl();
        PlantMonitorRecordMapper recordMapper = mock(PlantMonitorRecordMapper.class);
        setField(svc, "monitorRecordMapper", recordMapper);

        PlantMonitorRecordDO r1 = new PlantMonitorRecordDO();
        r1.setPlaceCode("111-001");
        PlantMonitorRecordDO r2 = new PlantMonitorRecordDO();
        r2.setPlaceCode("111-002");
        when(recordMapper.selectListByPlaceCodePrefixAndType("111", 1, "牡丹峰"))
                .thenReturn(Arrays.asList(r1, r2));

        Map<String, String> result = svc.getNextSiteCode("111", 1, "牡丹峰");

        assertEquals("111", result.get("prefix"));
        assertEquals("003", result.get("serial"));
        assertEquals("111-003", result.get("fullCode"));
        verify(recordMapper, times(1)).selectListByPlaceCodePrefixAndType("111", 1, "牡丹峰");
    }

    @Test
    public void testGetNextSiteCode_differentPlaceResetsSequence() throws Exception {
        PlantMonitorSiteServiceImpl svc = new PlantMonitorSiteServiceImpl();
        PlantMonitorRecordMapper recordMapper = mock(PlantMonitorRecordMapper.class);
        setField(svc, "monitorRecordMapper", recordMapper);

        when(recordMapper.selectListByPlaceCodePrefixAndType("111", 1, "小北湖"))
                .thenReturn(Collections.emptyList());

        Map<String, String> result = svc.getNextSiteCode("111", 1, "小北湖");

        assertEquals("111", result.get("prefix"));
        assertEquals("001", result.get("serial"));
        assertEquals("111-001", result.get("fullCode"));
        verify(recordMapper, times(1)).selectListByPlaceCodePrefixAndType("111", 1, "小北湖");
    }

    @Test
    public void testImportSiteList_createSupportsChineseType() throws Exception {
        PlantMonitorSiteServiceImpl svc = new PlantMonitorSiteServiceImpl();
        PlantMonitorSiteMapper siteMapper = mock(PlantMonitorSiteMapper.class);
        setField(svc, "siteMapper", siteMapper);

        PlantMonitorSiteImportExcelVO row = PlantMonitorSiteImportExcelVO.builder()
                .type("乔木层")
                .placeName("样地A")
                .placeCode("Q-001")
                .name("样地A")
                .plotArea("20m×20m")
                .longitude(116.12D)
                .latitude(39.12D)
                .altitude(120.5D)
                .description("新增测试")
                .build();
        when(siteMapper.selectByCodeAndSiteType("Q-001", 1)).thenReturn(null);

        PlantMonitorSiteImportRespVO result = svc.importSiteList(Collections.singletonList(row), false);

        assertEquals(Collections.singletonList("乔木层-Q-001"), result.getCreateKeys());
        assertTrue(result.getUpdateKeys().isEmpty());
        assertTrue(result.getFailureKeys().isEmpty());
        ArgumentCaptor<PlantMonitorSiteDO> captor = ArgumentCaptor.forClass(PlantMonitorSiteDO.class);
        verify(siteMapper).insert(captor.capture());
        PlantMonitorSiteDO inserted = captor.getValue();
        assertEquals("样地A", inserted.getName());
        assertEquals("Q-001", inserted.getCode());
        assertEquals(1, inserted.getType());
        assertEquals("样地A", inserted.getPlaceName());
        assertEquals("Q-001", inserted.getPlaceCode());
        assertEquals("20m×20m", inserted.getPlotArea());
    }

    @Test
    public void testImportSiteList_updateSupportsEnglishTypeAndKeepsExistingValues() throws Exception {
        PlantMonitorSiteServiceImpl svc = new PlantMonitorSiteServiceImpl();
        PlantMonitorSiteMapper siteMapper = mock(PlantMonitorSiteMapper.class);
        setField(svc, "siteMapper", siteMapper);

        PlantMonitorSiteDO existing = new PlantMonitorSiteDO();
        existing.setId(10L);
        existing.setName("旧名称");
        existing.setCode("G-001");
        existing.setType(2);
        existing.setPlaceName("旧地点");
        existing.setPlaceCode("G-001");
        existing.setPlotArea("旧面积");
        existing.setLongitude(100D);
        existing.setLatitude(30D);
        existing.setAltitude(80D);
        existing.setDescription("旧备注");
        when(siteMapper.selectByCodeAndSiteType("G-001", 2)).thenReturn(existing);

        PlantMonitorSiteImportExcelVO row = PlantMonitorSiteImportExcelVO.builder()
                .type("shrub")
                .placeName("新地点")
                .placeCode("G-001")
                .longitude(116.22D)
                .build();

        PlantMonitorSiteImportRespVO result = svc.importSiteList(Collections.singletonList(row), true);

        assertTrue(result.getCreateKeys().isEmpty());
        assertEquals(Collections.singletonList("灌木层-G-001"), result.getUpdateKeys());
        assertTrue(result.getFailureKeys().isEmpty());
        ArgumentCaptor<PlantMonitorSiteDO> captor = ArgumentCaptor.forClass(PlantMonitorSiteDO.class);
        verify(siteMapper).updateById(captor.capture());
        PlantMonitorSiteDO updated = captor.getValue();
        assertEquals(10L, updated.getId());
        assertEquals("新地点", updated.getName());
        assertEquals("新地点", updated.getPlaceName());
        assertEquals("旧面积", updated.getPlotArea());
        assertEquals(116.22D, updated.getLongitude());
        assertEquals(30D, updated.getLatitude());
        assertEquals("旧备注", updated.getDescription());
    }

    @Test
    public void testImportSiteList_reportsDuplicateAndRequiredFailures() throws Exception {
        PlantMonitorSiteServiceImpl svc = new PlantMonitorSiteServiceImpl();
        PlantMonitorSiteMapper siteMapper = mock(PlantMonitorSiteMapper.class);
        setField(svc, "siteMapper", siteMapper);

        PlantMonitorSiteDO existing = new PlantMonitorSiteDO();
        existing.setId(20L);
        existing.setCode("C-001");
        existing.setType(3);
        when(siteMapper.selectByCodeAndSiteType("C-001", 3)).thenReturn(existing);

        List<PlantMonitorSiteImportExcelVO> rows = Arrays.asList(
                PlantMonitorSiteImportExcelVO.builder()
                        .type("3")
                        .placeName("草本样地")
                        .placeCode("C-001")
                        .build(),
                PlantMonitorSiteImportExcelVO.builder()
                        .type("")
                        .placeName("缺类型样地")
                        .placeCode("MISS-TYPE")
                        .build(),
                PlantMonitorSiteImportExcelVO.builder()
                        .type("乔木层")
                        .placeCode("MISS-NAME")
                        .build()
        );

        PlantMonitorSiteImportRespVO result = svc.importSiteList(rows, false);

        assertTrue(result.getCreateKeys().isEmpty());
        assertTrue(result.getUpdateKeys().isEmpty());
        assertEquals(3, result.getFailureKeys().size());
        assertTrue(result.getFailureKeys().get("草本层-C-001").contains("样地已存在"));
        assertTrue(result.getFailureKeys().get("未设置类型-MISS-TYPE").contains("监测类型不能为空"));
        assertTrue(result.getFailureKeys().get("乔木层-MISS-NAME").contains("地点名称不能为空"));
        verify(siteMapper, never()).insert(any(PlantMonitorSiteDO.class));
        verify(siteMapper, never()).updateById(any(PlantMonitorSiteDO.class));
    }
}
