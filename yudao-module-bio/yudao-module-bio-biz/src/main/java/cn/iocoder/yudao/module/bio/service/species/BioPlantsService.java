package cn.iocoder.yudao.module.bio.service.species;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesCatalogFacetVO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsCreateReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsExportReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsPageReqVO;
import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BioPlantsUpdateReqVO;
import cn.iocoder.yudao.module.bio.dal.dataobject.species.BioPlantsDO;

import cn.iocoder.yudao.module.bio.controller.admin.species.vo.BatchImageUploadResultVO;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 植物信息 Service 接口
 */
public interface BioPlantsService {

    /**
     * 创建植物信息
     *
     * @param createReqVO 创建信息
     * @return 植物ID
     */
    Long createPlants(@Valid BioPlantsCreateReqVO createReqVO);

    /**
     * 更新植物信息
     *
     * @param updateReqVO 更新信息
     */
    void updatePlants(@Valid BioPlantsUpdateReqVO updateReqVO);

    /**
     * 删除植物信息
     *
     * @param id 植物ID
     */
    void deletePlants(Integer id);

    /**
     * 获得植物信息
     *
     * @param id 植物ID
     * @return 植物信息
     */
    BioPlantsDO getPlants(Integer id);

    /**
     * 获得植物信息列表
     *
     * @param ids 植物ID
     * @return 植物信息列表
     */
    List<BioPlantsDO> getPlantsList(Collection<Integer> ids);

    /**
     * 获得植物信息分页
     *
     * @param pageReqVO 分页查询
     * @return 植物信息分页
     */
    PageResult<BioPlantsDO> getPlantsPage(BioPlantsPageReqVO pageReqVO);

    List<SpeciesCatalogFacetVO> getPlantsFacets(BioPlantsPageReqVO req);

    /**
     * 获得植物信息列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 植物信息列表
     */
    List<BioPlantsDO> getPlantsList(BioPlantsExportReqVO exportReqVO);

    /**
     * 更新植物显示状态
     *
     * @param id        植物ID
     * @param displayed 显示状态
     */
    void updatePlantsDisplayStatus(Long id, Boolean displayed);

    /**
     * 导入植物数据
     *
     * @param dataList 植物数据列表，Excel 解析得到的数据
     * @return 导入结果，包含成功、跳过、失败的详细信息
     */
    cn.iocoder.yudao.module.bio.controller.admin.species.vo.SpeciesImportResultVO importPlants(
            List<Map<String, Object>> dataList);

    /**
     * 获得植物信息导出列表，包含分类层级信息
     *
     * @param exportReqVO 查询条件
     * @return 植物信息列表
     */
    List<BioPlantsDO> getPlantsExportList(BioPlantsExportReqVO exportReqVO);

    /**
     * 批量上传图片并自动匹配到物种
     *
     * @param zipFile ZIP压缩文件
     * @return 上传结果
     */
    BatchImageUploadResultVO batchUploadImages(MultipartFile zipFile);

}
