package cn.iocoder.yudao.module.plant.service.quadrat;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratSpeciesDO;

import javax.validation.Valid;
import java.util.Collection;
import java.util.List;

public interface PlantQuadratSpeciesService {

    Long createQuadratSpecies(@Valid PlantQuadratSpeciesCreateReqVO createReqVO);

    void updateQuadratSpecies(@Valid PlantQuadratSpeciesUpdateReqVO updateReqVO);

    void deleteQuadratSpecies(Long id);

    PlantQuadratSpeciesDO getQuadratSpecies(Long id);

    List<PlantQuadratSpeciesDO> getQuadratSpeciesList(Collection<Long> ids);

    PageResult<PlantQuadratSpeciesDO> getQuadratSpeciesPage(PlantQuadratSpeciesPageReqVO pageReqVO);

    List<PlantQuadratSpeciesDO> getQuadratSpeciesList(PlantQuadratSpeciesExportReqVO exportReqVO);

    PlantQuadratSpeciesImportRespVO importQuadratSpeciesList(List<PlantQuadratSpeciesImportExcelVO> importList,
                                                            boolean updateSupport);
}
