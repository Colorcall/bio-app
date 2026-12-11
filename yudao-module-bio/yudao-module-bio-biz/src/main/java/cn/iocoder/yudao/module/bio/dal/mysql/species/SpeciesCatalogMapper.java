package cn.iocoder.yudao.module.bio.dal.mysql.species;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesCatalogQuery;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesCatalogFacetVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioAnimalsDO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface SpeciesCatalogMapper {
    List<BioAnimalsDO> selectAnimals(@Param("req") SpeciesCatalogQuery req, @Param("tenantId") Long tenantId,
                                    @Param("offset") int offset);
    List<BioPlantsDO> selectPlants(@Param("req") SpeciesCatalogQuery req, @Param("tenantId") Long tenantId,
                                  @Param("offset") int offset);
    Long count(@Param("kind") String kind, @Param("req") SpeciesCatalogQuery req, @Param("tenantId") Long tenantId);
    List<SpeciesCatalogFacetVO> facets(@Param("kind") String kind, @Param("req") SpeciesCatalogQuery req,
                                      @Param("tenantId") Long tenantId);
}
