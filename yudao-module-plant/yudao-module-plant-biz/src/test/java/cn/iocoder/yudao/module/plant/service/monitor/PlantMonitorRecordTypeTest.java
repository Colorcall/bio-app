package cn.iocoder.yudao.module.plant.service.monitor;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.module.plant.dal.mysql.quadrat.PlantQuadratMapper;
import cn.iocoder.yudao.module.plant.dal.mysql.site.PlantMonitorSiteMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlantMonitorRecordTypeTest {
    private PlantMonitorRecordServiceImpl service;
    private PlantMonitorSiteMapper sites;
    private PlantQuadratMapper quadrats;

    @BeforeEach
    void setUp() {
        service = new PlantMonitorRecordServiceImpl();
        sites = mock(PlantMonitorSiteMapper.class);
        quadrats = mock(PlantQuadratMapper.class);
        ReflectionTestUtils.setField(service, "siteMapper", sites);
        ReflectionTestUtils.setField(service, "quadratMapper", quadrats);
        PlantMonitorSiteDO site = new PlantMonitorSiteDO();
        site.setId(4L);
        site.setType(1);
        when(sites.selectById(4L)).thenReturn(site);
        PlantQuadratDO quadrat = new PlantQuadratDO();
        quadrat.setId(9L);
        quadrat.setSiteId(4L);
        quadrat.setType(3);
        when(quadrats.selectById(9L)).thenReturn(quadrat);
    }

    @Test
    void grassLayerInTreeSiteKeepsGrassType() {
        assertEquals(3, service.resolveMonitoringType(3, 4L, 9L));
    }

    @Test
    void omittedTypeUsesQuadratLayerBeforeSiteDefault() {
        assertEquals(3, service.resolveMonitoringType(null, 4L, 9L));
    }

    @Test
    void explicitLayerWithoutQuadratIsNotOverridden() {
        assertEquals(2, service.resolveMonitoringType(2, 4L, null));
        assertEquals(1, service.resolveMonitoringType(null, 4L, null));
    }

    @Test
    void mismatchedLayerIsRejectedRatherThanReclassified() {
        assertThrows(ServiceException.class, () -> service.resolveMonitoringType(1, 4L, 9L));
    }

    @Test
    void quadratFromAnotherSiteAndMissingQuadratAreRejected() {
        assertThrows(ServiceException.class, () -> service.resolveMonitoringType(3, 5L, 9L));
        assertThrows(ServiceException.class, () -> service.resolveMonitoringType(3, 4L, 10L));
    }

    @Test
    void invalidOrUnknownLayerIsRejected() {
        assertThrows(ServiceException.class, () -> service.resolveMonitoringType(0, 4L, null));
        assertThrows(ServiceException.class, () -> service.resolveMonitoringType(4, 4L, null));
        assertThrows(ServiceException.class, () -> service.resolveMonitoringType(null, null, null));
    }
}
