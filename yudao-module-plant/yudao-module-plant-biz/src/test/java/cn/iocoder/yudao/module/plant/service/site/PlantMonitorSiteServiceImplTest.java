package cn.iocoder.yudao.module.plant.service.site;

import cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO;
import cn.iocoder.yudao.module.plant.dal.mysql.monitor.PlantMonitorRecordMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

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
}
