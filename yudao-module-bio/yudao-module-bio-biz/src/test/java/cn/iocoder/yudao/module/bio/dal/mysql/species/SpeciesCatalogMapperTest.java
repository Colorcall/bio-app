package cn.iocoder.yudao.module.bio.dal.mysql.species;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioAnimalsPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsPageReqVO;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.junit.jupiter.api.Test;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SpeciesCatalogMapperTest {
    private MybatisConfiguration configuration() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        String resource = "mapper/species/SpeciesCatalogMapper.xml";
        InputStream stream = getClass().getClassLoader().getResourceAsStream(resource);
        assertNotNull(stream);
        new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
        return configuration;
    }

    @Test
    void mapperLoadsAndVisibilityFiltersBindForRowsCountsAndFacets() {
        MybatisConfiguration configuration = configuration();
        BioAnimalsPageReqVO req = new BioAnimalsPageReqVO();
        req.setDisplayed(false);
        req.setUnclassified(false);
        req.setGenusId(3L);
        req.setClassName("测试纲");
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("req", req); parameters.put("kind", "animal");
        parameters.put("tenantId", 1L); parameters.put("offset", 20);
        for (String method : new String[]{"selectAnimals", "count", "facets"}) {
            BoundSql sql = configuration.getMappedStatement(SpeciesCatalogMapper.class.getName()+"."+method).getBoundSql(parameters);
            assertTrue(sql.getSql().contains("s.displayed = ?"));
            assertTrue(sql.getSql().contains("s.tenant_id = ?"));
            assertTrue(sql.getParameterMappings().stream().anyMatch(p -> p.getProperty().equals("req.genusId")));
            assertTrue(sql.getParameterMappings().stream().anyMatch(p -> p.getProperty().equals("req.className")));
        }
    }

    @Test
    void plantExportSizeDoesNotGenerateNegativeLimit() {
        BioPlantsPageReqVO req = new BioPlantsPageReqVO();
        req.setPageSize(-1);
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("req", req); parameters.put("tenantId", 1L); parameters.put("offset", 0);
        String sql = configuration().getMappedStatement(SpeciesCatalogMapper.class.getName()+".selectPlants").getBoundSql(parameters).getSql();
        assertFalse(sql.contains("LIMIT"));
        assertTrue(sql.contains("s.plant_id ASC"));
    }
}
