package cn.iocoder.yudao.module.animal.service.mammalmonitor;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.mammalmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalMonitorDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MonitorRecordSpeciesDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalCameraTrapDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

/**
 * 兽类监测 Service 接口
 *
 * @author 芋道源码
 */
public interface MammalMonitorService {

    /**
     * 创建兽类监测
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createMammalMonitor(@Valid MammalMonitorSaveReqVO createReqVO);

    /**
     * 更新兽类监测
     *
     * @param updateReqVO 更新信息
     */
    void updateMammalMonitor(@Valid MammalMonitorSaveReqVO updateReqVO);

    /**
     * 删除兽类监测
     *
     * @param id 编号
     */
    void deleteMammalMonitor(Long id);

    /**
     * 获得兽类监测
     *
     * @param id 编号
     * @return 兽类监测
     */
    MammalMonitorDO getMammalMonitor(Long id);

    /**
     * 获得兽类监测分页
     *
     * @param pageReqVO 分页查询
     * @return 兽类监测分页
     */
    PageResult<MammalMonitorDO> getMammalMonitorPage(MammalMonitorPageReqVO pageReqVO);

    /**
     * 获得导出用的「主表 + 物种明细」列表
     *
     * @param pageReqVO 主表筛选条件
     * @return 导出 VO 列表
     */
    List<MammalMonitorExportExcelVO> getMammalMonitorExportList(MammalMonitorPageReqVO pageReqVO);

    // ==================== 子表（兽类监测记录-物种明细） ====================

    /**
     * 获得兽类监测记录-物种明细列表
     *
     * @param recordId 关联主表ID(monitor_record_main.id)
     * @return 兽类监测记录-物种明细列表
     */
    List<MonitorRecordSpeciesDO> getMonitorRecordSpeciesListByRecordId(Long recordId);

    // ==================== 子表（兽类监测-红外相机记录） ====================

    /**
     * 获得兽类监测-红外相机记录列表
     *
     * @param recordId 关联主表ID(monitor_record_main.id)
     * @return 兽类监测-红外相机记录列表
     */
    List<MammalCameraTrapDO> getMammalCameraTrapListByRecordId(Long recordId);

    /**
     * 批量导入兽类监测记录
     *
     * @param importList     导入的监测记录及物种明细列表
     * @param isUpdateSupport 是否支持对已存在记录进行更新
     * @return 导入结果统计
     */
    MammalMonitorImportRespVO importMammalMonitorList(List<MammalMonitorImportExcelVO> importList,
                                                      boolean isUpdateSupport);

    /**
     * 导入兽类监测-红外相机模板数据
     *
     * @param dataList        Excel 解析后的原始数据
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果统计
     */
    MammalMonitorImportRespVO importCameraTrapTemplate(List<Map<String, String>> dataList,
                                                       boolean isUpdateSupport);

}