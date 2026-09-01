package cn.iocoder.yudao.module.plant.service.quadrat;

import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import cn.iocoder.yudao.module.plant.dal.mysql.quadrat.PlantQuadratMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

public class PlantQuadratServiceImplTest {

    private void setField(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(target, value);
    }

    @Test
    public void testGetNextQuadratCode_samePrefixContinuesSequence() throws Exception {
        PlantQuadratServiceImpl svc = new PlantQuadratServiceImpl();
        PlantQuadratMapper quadratMapper = mock(PlantQuadratMapper.class);
        setField(svc, "quadratMapper", quadratMapper);

        PlantQuadratDO q1 = new PlantQuadratDO();
        q1.setCode("QMYD-001-01");
        PlantQuadratDO q2 = new PlantQuadratDO();
        q2.setCode("QMYD-001-02");
        when(quadratMapper.selectListByCodePrefixAndType("QMYD-001", 1))
                .thenReturn(Arrays.asList(q1, q2));

        Map<String, String> result = svc.getNextQuadratCode("QMYD-001", 1);

        assertEquals("QMYD-001", result.get("prefix"));
        assertEquals("03", result.get("serial"));
        assertEquals("QMYD-001-03", result.get("fullCode"));
        verify(quadratMapper, times(1)).selectListByCodePrefixAndType("QMYD-001", 1);
    }

    @Test
    public void testGetNextQuadratCode_emptyPrefixStartsFrom01() throws Exception {
        PlantQuadratServiceImpl svc = new PlantQuadratServiceImpl();
        PlantQuadratMapper quadratMapper = mock(PlantQuadratMapper.class);
        setField(svc, "quadratMapper", quadratMapper);

        when(quadratMapper.selectListByCodePrefixAndType("QMYD-002", 1))
                .thenReturn(Collections.emptyList());

        Map<String, String> result = svc.getNextQuadratCode("QMYD-002", 1);

        assertEquals("QMYD-002", result.get("prefix"));
        assertEquals("01", result.get("serial"));
        assertEquals("QMYD-002-01", result.get("fullCode"));
        verify(quadratMapper, times(1)).selectListByCodePrefixAndType("QMYD-002", 1);
    }
}
