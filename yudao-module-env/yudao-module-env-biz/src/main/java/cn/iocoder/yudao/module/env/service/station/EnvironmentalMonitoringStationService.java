package cn.iocoder.yudao.module.env.service.station;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationPageReqVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationSaveReqVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationImportVO;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationImportRespVO;
import cn.iocoder.yudao.module.env.dal.dataobject.station.EnvironmentalMonitoringStationDO;

import javax.validation.Valid;
import java.util.List;

/**
 * 环境监测站点 Service 接口
 *
 * @author 芋道源码
 */
public interface EnvironmentalMonitoringStationService {

    /**
     * 创建环境监测站点
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createEnvironmentalMonitoringStation(@Valid EnvironmentalMonitoringStationSaveReqVO createReqVO);

    /**
     * 更新环境监测站点
     *
     * @param updateReqVO 更新信息
     */
    void updateEnvironmentalMonitoringStation(@Valid EnvironmentalMonitoringStationSaveReqVO updateReqVO);

    /**
     * 删除环境监测站点
     *
     * @param id 编号
     */
    void deleteEnvironmentalMonitoringStation(Long id);

    /**
     * 批量删除环境监测站点
     * @param ids 编号列表
     */
    void deleteEnvironmentalMonitoringStationBatch(List<Long> ids);

    /**
     * 获得环境监测站点
     *
     * @param id 编号
     * @return 环境监测站点
     */
    EnvironmentalMonitoringStationDO getEnvironmentalMonitoringStation(Long id);

    /**
     * 获得环境监测站点分页
     *
     * @param pageReqVO 分页查询
     * @return 环境监测站点分页
     */
    PageResult<EnvironmentalMonitoringStationDO> getEnvironmentalMonitoringStationPage(EnvironmentalMonitoringStationPageReqVO pageReqVO);

    /**
     * 获得环境监测站点列表, 用于 Excel 导出
     *
     * @param exportReqVO 查询条件
     * @return 环境监测站点列表
     */
    List<EnvironmentalMonitoringStationDO> getEnvironmentalMonitoringStationList(EnvironmentalMonitoringStationPageReqVO exportReqVO);

    /**
     * 批量导入环境监测站点
     *
     * @param list 导入数据
     * @param updateSupport 是否支持更新已存在的数据
     * @return 导入结果
     */
    EnvironmentalMonitoringStationImportRespVO importEnvironmentalMonitoringStationList(List<EnvironmentalMonitoringStationImportVO> list,
                                                                                         Boolean updateSupport);

}
