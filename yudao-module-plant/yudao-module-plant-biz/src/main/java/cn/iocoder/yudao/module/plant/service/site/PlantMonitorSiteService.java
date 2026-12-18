package cn.iocoder.yudao.module.plant.service.site;

import java.util.*;
import javax.validation.*;

import cn.iocoder.yudao.module.plant.controller.admin.site.vo.*;
import cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 监测点位 Service 接口
 */
public interface PlantMonitorSiteService {

    /**
     * 创建监测点位
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createSite(@Valid PlantMonitorSiteCreateReqVO createReqVO);

    /**
     * 更新监测点位
     *
     * @param updateReqVO 更新信息
     */
    void updateSite(@Valid PlantMonitorSiteUpdateReqVO updateReqVO);

    /**
     * 删除监测点位
     *
     * @param id 编号
     * @param cascade 是否同步删除该样地下的样方数据
     */
    void deleteSite(Long id, Boolean cascade);

    /**
     * 获得监测点位
     *
     * @param id 编号
     * @return 监测点位
     */
    PlantMonitorSiteDO getSite(Long id);

    /**
     * 获得监测点位列表
     *
     * @param ids 编号
     * @return 监测点位列表
     */
    List<PlantMonitorSiteDO> getSiteList(Collection<Long> ids);

    /**
     * 获得监测点位分页
     *
     * @param pageReqVO 分页查询
     * @return 监测点位分页
     */
    PageResult<PlantMonitorSiteRespVO> getSitePage(PlantMonitorSitePageReqVO pageReqVO);

    /**
     * 获得监测点位列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 监测点位列表
     */
    List<PlantMonitorSiteDO> getSiteList(PlantMonitorSiteExportReqVO exportReqVO);

    /**
     * 导入植物样地列表
     *
     * @param importList 导入列表
     * @param updateSupport 是否支持更新
     * @return 导入结果
     */
    PlantMonitorSiteImportRespVO importSiteList(List<PlantMonitorSiteImportExcelVO> importList, boolean updateSupport);

    /**
     * 校验监测点位的编码唯一性
     *
     * @param code 编码
     * @param id 编号
     */
    void validateSiteCodeUnique(String code, Long id);
    
    /**
     * 根据编码获取监测点位
     *
     * @param code 监测点位编码
     * @return 监测点位
     */
    PlantMonitorSiteDO getSiteByCode(String code);

    /**
     * 根据编码 + 监测类型获取监测点位
     *
     * @param code 监测点位编码
     * @param type 监测类型：1-乔木层，2-灌木层，3-草本层
     * @return 监测点位
     */
    PlantMonitorSiteDO getSiteByCodeAndType(String code, Integer type);

    /**
     * 根据前缀和监测类型生成下一个样地编号
     *
     * @param prefix 前缀
     * @param type 监测类型
     * @return 编号信息
     */
    Map<String, String> getNextSiteCode(String prefix, Integer type, String placeName);
    
    /**
     * 获得监测点位简化列表，用于下拉选择
     *
     * @return 监测点位简化列表
     */
    List<PlantMonitorSiteDO> getSimpleSiteList();

}
