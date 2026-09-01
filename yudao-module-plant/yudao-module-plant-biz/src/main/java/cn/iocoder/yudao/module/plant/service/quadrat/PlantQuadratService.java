package cn.iocoder.yudao.module.plant.service.quadrat;

import java.util.Map;
import java.util.*;
import javax.validation.*;

import cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 植物样方 Service 接口
 */
public interface PlantQuadratService {

    /**
     * 创建样方
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createQuadrat(@Valid PlantQuadratCreateReqVO createReqVO);

    /**
     * 更新样方
     *
     * @param updateReqVO 更新信息
     */
    void updateQuadrat(@Valid PlantQuadratUpdateReqVO updateReqVO);

    /**
     * 删除样方
     *
     * @param id 编号
     */
    void deleteQuadrat(Long id);

    /**
     * 获得样方
     *
     * @param id 编号
     * @return 样方
     */
    PlantQuadratDO getQuadrat(Long id);

    /**
     * 获得样方列表
     *
     * @param ids 编号
     * @return 样方列表
     */
    List<PlantQuadratDO> getQuadratList(Collection<Long> ids);

    /**
     * 获得指定站点的样方列表
     *
     * @param siteId 站点ID
     * @return 样方列表
     */
    List<PlantQuadratDO> getQuadratListBySiteId(Long siteId);

    /**
     * 获得样方分页
     *
     * @param pageReqVO 分页查询
     * @return 样方分页
     */
    PageResult<PlantQuadratDO> getQuadratPage(PlantQuadratPageReqVO pageReqVO);

    /**
     * 获得样方列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 样方列表
     */
    List<PlantQuadratDO> getQuadratList(PlantQuadratExportReqVO exportReqVO);

    /**
     * 校验样方的编码唯一性
     *
     * @param code 编码
     * @param id 编号
     */
    void validateQuadratCodeUnique(String code, Long id);
    
    /**
     * 根据编码获取样方
     *
     * @param code 样方编码
     * @return 样方
     */
    PlantQuadratDO getQuadratByCode(String code);
    
    /**
     * 根据编码和站点ID获取样方
     *
     * @param code 样方编码
     * @param siteId 站点ID
     * @return 样方
     */
    PlantQuadratDO getQuadratByCode(String code, Long siteId);

    Map<String, String> getNextQuadratCode(String prefix, Integer type);
}
