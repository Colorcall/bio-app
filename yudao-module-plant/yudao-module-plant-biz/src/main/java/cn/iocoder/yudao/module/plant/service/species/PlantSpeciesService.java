package cn.iocoder.yudao.module.plant.service.species;

import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesDetailRespVO;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesFindOrCreateReqVO;
import cn.iocoder.yudao.module.plant.controller.admin.species.vo.PlantSpeciesRespVO;

import java.util.List;

/**
 * 植物物种 Service 接口
 *
 * @author 系统
 */
public interface PlantSpeciesService {

    /**
     * 搜索植物物种
     *
     * @param keyword 搜索关键字(中文名或拉丁名)
     * @return 物种列表
     */
    List<PlantSpeciesRespVO> searchPlantSpecies(String keyword);

    /**
     * 查找或创建植物物种
     * 先根据中文名或拉丁名查找，找不到就创建新记录
     *
     * @param chineseName 中文名
     * @param latinName 拉丁名
     * @return 物种信息
     */
    PlantSpeciesRespVO findOrCreatePlantSpecies(String chineseName, String latinName);

    /**
     * 批量查找或创建植物物种
     *
     * @param reqVOList 批量请求
     * @return 物种列表
     */
    List<PlantSpeciesRespVO> batchFindOrCreatePlantSpecies(List<PlantSpeciesFindOrCreateReqVO> reqVOList);

    /**
     * 获取植物物种详情
     *
     * @param id 物种ID
     * @return 详细信息
     */
    PlantSpeciesDetailRespVO getPlantSpeciesDetail(Long id);
}
