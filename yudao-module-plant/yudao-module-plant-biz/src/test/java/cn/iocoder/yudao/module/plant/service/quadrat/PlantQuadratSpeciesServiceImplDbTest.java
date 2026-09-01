package cn.iocoder.yudao.module.plant.service.quadrat;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.tenant.config.TenantProperties;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.tenant.core.db.TenantDatabaseInterceptor;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratSpeciesCreateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratSpeciesImportExcelVO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratSpeciesImportRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.PlantQuadratSpeciesPageReqVO;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratSpeciesDO;
import cn.iocoder.yudao.module.plant.dal.mysql.quadrat.PlantQuadratSpeciesMapper;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;

@Import({PlantQuadratSpeciesServiceImpl.class, PlantQuadratSpeciesServiceImplDbTest.TenantTestConfiguration.class})
public class PlantQuadratSpeciesServiceImplDbTest extends BaseDbUnitTest {

    @Resource
    private PlantQuadratSpeciesServiceImpl quadratSpeciesService;

    @Resource
    private PlantQuadratSpeciesMapper quadratSpeciesMapper;

    @org.springframework.boot.test.mock.mockito.MockBean
    private PlantQuadratService quadratService;

    @org.springframework.boot.test.mock.mockito.MockBean
    private cn.iocoder.yudao.module.bio.dal.mysql.species.BioPlantsMapper bioPlantsMapper;

    @AfterEach
    public void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    public void testPageFilterByQuadratIdAndType() {
        given(quadratService.getQuadrat(anyLong())).willReturn(new cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO());

        TenantContextHolder.setTenantId(1L);
        
        PlantQuadratSpeciesDO record1 = new PlantQuadratSpeciesDO();
        record1.setTenantId(1L);
        record1.setQuadratId(100L);
        record1.setType(1);
        record1.setPlantId(1);
        record1.setPlantNameCn("Record1");
        quadratSpeciesMapper.insert(record1);

        PlantQuadratSpeciesDO record2 = new PlantQuadratSpeciesDO();
        record2.setTenantId(1L);
        record2.setQuadratId(100L);
        record2.setType(2);
        record2.setPlantId(2);
        record2.setPlantNameCn("Record2");
        quadratSpeciesMapper.insert(record2);

        PlantQuadratSpeciesDO record3 = new PlantQuadratSpeciesDO();
        record3.setTenantId(1L);
        record3.setQuadratId(200L);
        record3.setType(1);
        record3.setPlantId(3);
        record3.setPlantNameCn("Record3");
        quadratSpeciesMapper.insert(record3);

        PlantQuadratSpeciesPageReqVO pageReqVO = new PlantQuadratSpeciesPageReqVO();
        pageReqVO.setPageNo(1);
        pageReqVO.setPageSize(10);
        pageReqVO.setQuadratId(100L);
        pageReqVO.setType(1);

        PageResult<PlantQuadratSpeciesDO> page = quadratSpeciesService.getQuadratSpeciesPage(pageReqVO);
        
        assertEquals(1L, page.getTotal());
        assertEquals(1, page.getList().size());
        assertEquals(Integer.valueOf(1), page.getList().get(0).getPlantId());
        assertEquals("Record1", page.getList().get(0).getPlantNameCn());
    }

    @Test
    public void testDeleteThenCreateShouldRestore() {
        given(quadratService.getQuadrat(anyLong())).willReturn(new cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO());

        TenantContextHolder.setTenantId(1L);
        PlantQuadratSpeciesDO seed = new PlantQuadratSpeciesDO();
        seed.setQuadratId(101L);
        seed.setType(1);
        seed.setPlantId(2);
        seed.setPlantNameCn("CN2");
        seed.setPlantNameLat("LAT2");
        seed.setRemark("old");
        quadratSpeciesMapper.insert(seed);
        Long id = seed.getId();

        quadratSpeciesService.deleteQuadratSpecies(id);

        PlantQuadratSpeciesCreateReqVO createReqVO = new PlantQuadratSpeciesCreateReqVO();
        createReqVO.setQuadratId(101L);
        createReqVO.setType(1);
        createReqVO.setPlantId(2);
        createReqVO.setPlantNameCn("CN2");
        createReqVO.setPlantNameLat("LAT2");
        createReqVO.setRemark("new");

        Long restoredId = quadratSpeciesService.createQuadratSpecies(createReqVO);
        assertEquals(id, restoredId);

        PlantQuadratSpeciesDO db = quadratSpeciesMapper.selectById(id);
        assertNotNull(db);
        assertFalse(Boolean.TRUE.equals(db.getDeleted()));
        assertEquals("new", db.getRemark());
    }

    @Test
    public void testImportUpdateSupportTrue_updateAndRestore() {
        given(quadratService.getQuadrat(anyLong())).willReturn(new cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO());

        TenantContextHolder.setTenantId(1L);
        PlantQuadratSpeciesDO existed = new PlantQuadratSpeciesDO();
        existed.setQuadratId(102L);
        existed.setType(1);
        existed.setPlantId(3);
        existed.setPlantNameCn("CN3");
        existed.setPlantNameLat("LAT3");
        existed.setRemark("old1");
        quadratSpeciesMapper.insert(existed);

        PlantQuadratSpeciesDO deleted = new PlantQuadratSpeciesDO();
        deleted.setQuadratId(103L);
        deleted.setType(1);
        deleted.setPlantId(4);
        deleted.setPlantNameCn("CN4");
        deleted.setPlantNameLat("LAT4");
        deleted.setRemark("old2");
        quadratSpeciesMapper.insert(deleted);
        quadratSpeciesMapper.deleteById(deleted.getId());

        PlantQuadratSpeciesImportExcelVO row1 = PlantQuadratSpeciesImportExcelVO.builder()
                .quadratId(102L).type(1).plantId(3).plantNameCn("CN3").plantNameLat("LAT3").remark("new1")
                .build();
        PlantQuadratSpeciesImportExcelVO row2 = PlantQuadratSpeciesImportExcelVO.builder()
                .quadratId(103L).type(1).plantId(4).plantNameCn("CN4").plantNameLat("LAT4").remark("new2")
                .build();

        PlantQuadratSpeciesImportRespVO resp = quadratSpeciesService.importQuadratSpeciesList(Arrays.asList(row1, row2), true);
        assertNotNull(resp);
        assertEquals(0, resp.getCreateKeys().size());
        assertEquals(2, resp.getUpdateKeys().size());
        assertTrue(resp.getFailureKeys().isEmpty());

        PlantQuadratSpeciesDO db1 = quadratSpeciesMapper.selectById(existed.getId());
        assertEquals("new1", db1.getRemark());

        PlantQuadratSpeciesDO db2 = quadratSpeciesMapper.selectById(deleted.getId());
        assertFalse(Boolean.TRUE.equals(db2.getDeleted()));
        assertEquals("new2", db2.getRemark());
    }

    @Configuration(proxyBeanMethods = false)
    public static class TenantTestConfiguration {

        @Bean
        public TenantProperties tenantProperties() {
            TenantProperties properties = new TenantProperties();
            properties.setEnable(true);
            properties.setIgnoreTables(Collections.emptySet());
            return properties;
        }

        @Bean
        public MybatisPlusInterceptor mybatisPlusInterceptor() {
            TenantProperties properties = tenantProperties();
            MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
            interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantDatabaseInterceptor(properties)));
            interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
            return interceptor;
        }
    }
}
