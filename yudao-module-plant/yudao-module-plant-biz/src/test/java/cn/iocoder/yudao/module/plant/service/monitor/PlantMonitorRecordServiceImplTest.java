package cn.iocoder.yudao.module.plant.service.monitor;

import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordCreateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorRecordUpdateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.monitor.vo.PlantMonitorSpeciesItemVO;
import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesHerbDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.species.PlantMonitorSpeciesShrubDO;
import cn.iocoder.yudao.module.plant.dal.mysql.monitor.PlantMonitorRecordMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.site.PlantMonitorSiteMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesHerbMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.species.PlantMonitorSpeciesShrubMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class PlantMonitorRecordServiceImplTest {

    private double[] invokeParse(String raw) throws Exception {
        PlantMonitorRecordServiceImpl svc = new PlantMonitorRecordServiceImpl();
        Method m = PlantMonitorRecordServiceImpl.class.getDeclaredMethod("parseQuadratSize", String.class);
        m.setAccessible(true);
        Object result = m.invoke(svc, raw);
        return (double[]) result;
    }

    @Test
    public void testParseQuadratSize_basic() throws Exception {
        double[] r = invokeParse("10m×10m");
        assertNotNull(r);
        assertEquals(10.0, r[0], 1e-6);
        assertEquals(10.0, r[1], 1e-6);
        assertEquals(100.0, r[2], 1e-6);
    }

    @Test
    public void testParseQuadratSize_variants() throws Exception {
        assertArrayEquals(new double[]{10.0, 20.0, 200.0}, invokeParse("10×20"), 1e-6);
        assertArrayEquals(new double[]{5.5, 3.2, 17.6}, invokeParse("5.5x3.2"), 1e-6);
        assertArrayEquals(new double[]{8.0, 6.0, 48.0}, invokeParse("8 X 6 米"), 1e-6);
        assertArrayEquals(new double[]{2.0, 2.0, 4.0}, invokeParse("2*2m"), 1e-6);
    }

    @Test
    public void testParseQuadratSize_invalid() throws Exception {
        assertNull(invokeParse(null));
        assertNull(invokeParse(""));
        assertNull(invokeParse("10"));
        assertNull(invokeParse("10×"));
        assertNull(invokeParse("a×b"));
        assertNull(invokeParse("-1×2"));
        assertNull(invokeParse("0×2"));
    }

    private void setField(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }

    private void invokeProcessAndInsert(PlantMonitorRecordServiceImpl svc, Long recordId, Integer type,
            List<PlantMonitorSpeciesItemVO> items) throws Exception {
        Method m = PlantMonitorRecordServiceImpl.class.getDeclaredMethod("processAndInsertSpecies", Long.class,
                Integer.class, List.class);
        m.setAccessible(true);
        m.invoke(svc, recordId, type, items);
    }

    @Test
    public void testProcessAndInsertSpecies_shrub_onlyExactDuplicateSkipped() throws Exception {
        PlantMonitorRecordServiceImpl svc = new PlantMonitorRecordServiceImpl();

        PlantMonitorSpeciesShrubMapper shrubMapper = mock(PlantMonitorSpeciesShrubMapper.class);
        when(shrubMapper.insert(any(PlantMonitorSpeciesShrubDO.class))).thenReturn(1);
        setField(svc, "speciesShrubMapper", shrubMapper);

        PlantMonitorSpeciesItemVO a = new PlantMonitorSpeciesItemVO();
        a.setPlantId(1);
        a.setPlantNameCn("灌木A");
        a.setPlantNameLat("ShrubA");
        a.setClusterCount(1);
        a.setMaxBaseDiameter(new BigDecimal("1.1"));
        a.setAvgBaseDiameter(new BigDecimal("1.0"));
        a.setCoverage(new BigDecimal("20"));
        a.setMaxHeight(new BigDecimal("1.2"));
        a.setAvgHeight(new BigDecimal("1.0"));
        a.setPhenology("P1");
        a.setPhotoName("p1");
        a.setRemark("r1");

        PlantMonitorSpeciesItemVO b = new PlantMonitorSpeciesItemVO();
        b.setPlantId(1);
        b.setPlantNameCn("灌木A");
        b.setPlantNameLat("ShrubA");
        b.setClusterCount(1);
        b.setMaxBaseDiameter(new BigDecimal("1.1"));
        b.setAvgBaseDiameter(new BigDecimal("1.0"));
        b.setCoverage(new BigDecimal("21")); // 与 a 不同
        b.setMaxHeight(new BigDecimal("1.2"));
        b.setAvgHeight(new BigDecimal("1.0"));
        b.setPhenology("P1");
        b.setPhotoName("p1");
        b.setRemark("r1");

        PlantMonitorSpeciesItemVO a2 = new PlantMonitorSpeciesItemVO();
        a2.setPlantId(1);
        a2.setPlantNameCn("灌木A");
        a2.setPlantNameLat("ShrubA");
        a2.setClusterCount(1);
        a2.setMaxBaseDiameter(new BigDecimal("1.10"));
        a2.setAvgBaseDiameter(new BigDecimal("1.00"));
        a2.setCoverage(new BigDecimal("20.0")); // 与 a 数值等价
        a2.setMaxHeight(new BigDecimal("1.20"));
        a2.setAvgHeight(new BigDecimal("1.0"));
        a2.setPhenology("P1");
        a2.setPhotoName("p1");
        a2.setRemark("r1");

        invokeProcessAndInsert(svc, 100L, 2, Arrays.asList(a, b, a2));

        verify(shrubMapper, times(2)).insert(any(PlantMonitorSpeciesShrubDO.class));
    }

    @Test
    public void testProcessAndInsertSpecies_herb_onlyExactDuplicateSkipped() throws Exception {
        PlantMonitorRecordServiceImpl svc = new PlantMonitorRecordServiceImpl();

        PlantMonitorSpeciesHerbMapper herbMapper = mock(PlantMonitorSpeciesHerbMapper.class);
        when(herbMapper.insert(any(PlantMonitorSpeciesHerbDO.class))).thenReturn(1);
        setField(svc, "speciesHerbMapper", herbMapper);

        PlantMonitorSpeciesItemVO a = new PlantMonitorSpeciesItemVO();
        a.setPlantId(2);
        a.setPlantNameCn("草本A");
        a.setPlantNameLat("HerbA");
        a.setDensity(new BigDecimal("10"));
        a.setCoverage(new BigDecimal("30"));
        a.setAbundance(new BigDecimal("5"));
        a.setMaxHeight(new BigDecimal("0.8"));
        a.setAvgHeight(new BigDecimal("0.6"));
        a.setPhenology("H1");
        a.setPhotoName("hp1");
        a.setRemark("hr1");

        PlantMonitorSpeciesItemVO b = new PlantMonitorSpeciesItemVO();
        b.setPlantId(2);
        b.setPlantNameCn("草本A");
        b.setPlantNameLat("HerbA");
        b.setDensity(new BigDecimal("11")); // 与 a 不同
        b.setCoverage(new BigDecimal("30"));
        b.setAbundance(new BigDecimal("5"));
        b.setMaxHeight(new BigDecimal("0.8"));
        b.setAvgHeight(new BigDecimal("0.6"));
        b.setPhenology("H1");
        b.setPhotoName("hp1");
        b.setRemark("hr1");

        PlantMonitorSpeciesItemVO a2 = new PlantMonitorSpeciesItemVO();
        a2.setPlantId(2);
        a2.setPlantNameCn("草本A");
        a2.setPlantNameLat("HerbA");
        a2.setDensity(new BigDecimal("10.0")); // 与 a 数值等价
        a2.setCoverage(new BigDecimal("30.00"));
        a2.setAbundance(new BigDecimal("5.0"));
        a2.setMaxHeight(new BigDecimal("0.80"));
        a2.setAvgHeight(new BigDecimal("0.6"));
        a2.setPhenology("H1");
        a2.setPhotoName("hp1");
        a2.setRemark("hr1");

        invokeProcessAndInsert(svc, 200L, 3, Arrays.asList(a, b, a2));

        verify(herbMapper, times(2)).insert(any(PlantMonitorSpeciesHerbDO.class));
    }

    @Test
    public void testCreateMonitorRecord_siteTypeNull_shouldUseRequestType() throws Exception {
        PlantMonitorRecordServiceImpl svc = new PlantMonitorRecordServiceImpl();

        PlantMonitorSiteMapper siteMapper = mock(PlantMonitorSiteMapper.class);
        PlantMonitorSiteDO site = new PlantMonitorSiteDO();
        site.setId(1L);
        site.setType(null);
        when(siteMapper.selectById(1L)).thenReturn(site);
        setField(svc, "siteMapper", siteMapper);

        PlantMonitorRecordMapper recordMapper = mock(PlantMonitorRecordMapper.class);
        setField(svc, "monitorRecordMapper", recordMapper);

        PlantMonitorRecordCreateReqVO reqVO = new PlantMonitorRecordCreateReqVO();
        reqVO.setSiteId(1L);
        reqVO.setType(1);
        reqVO.setMonitorUser("单测");
        reqVO.setPlaceCode("TREE-001");

        assertDoesNotThrow(() -> svc.createMonitorRecord(reqVO));
        verify(recordMapper, times(1)).insert(any(PlantMonitorRecordDO.class));
    }

    @Test
    public void testUpdateMonitorRecord_siteTypeNull_shouldUseRequestType() throws Exception {
        PlantMonitorRecordServiceImpl svc = new PlantMonitorRecordServiceImpl();

        PlantMonitorRecordMapper recordMapper = mock(PlantMonitorRecordMapper.class);
        PlantMonitorRecordDO existed = new PlantMonitorRecordDO();
        existed.setId(10L);
        existed.setSiteId(1L);
        existed.setType(1);
        when(recordMapper.selectById(10L)).thenReturn(existed);
        setField(svc, "monitorRecordMapper", recordMapper);

        PlantMonitorSiteMapper siteMapper = mock(PlantMonitorSiteMapper.class);
        PlantMonitorSiteDO site = new PlantMonitorSiteDO();
        site.setId(1L);
        site.setType(null);
        when(siteMapper.selectById(1L)).thenReturn(site);
        setField(svc, "siteMapper", siteMapper);

        PlantMonitorRecordUpdateReqVO reqVO = new PlantMonitorRecordUpdateReqVO();
        reqVO.setId(10L);
        reqVO.setSiteId(1L);
        reqVO.setType(1);
        reqVO.setMonitorUser("单测");
        reqVO.setPlaceCode("TREE-001");

        assertDoesNotThrow(() -> svc.updateMonitorRecord(reqVO));
        verify(recordMapper, times(1)).updateById(any(PlantMonitorRecordDO.class));
    }
}
