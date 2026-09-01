package cn.iocoder.yudao.module.animal.service.birdmonitor;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.monitorDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.MeasurementDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.SurveyDetailDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.CameraTrapRecordDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.VoiceprintRecordDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

/**
 * 鸟类监测 Service 接口
 *
 * @author 芋道源码
 */
public interface monitorService {

    /**
     * 创建鸟类监测
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createmonitor(@Valid monitorSaveReqVO createReqVO);

    /**
     * 更新鸟类监测
     *
     * @param updateReqVO 更新信息
     */
    void updatemonitor(@Valid monitorSaveReqVO updateReqVO);

    /**
     * 删除鸟类监测
     *
     * @param id 编号
     */
    void deletemonitor(Long id);

    /**
     * 获得鸟类监测
     *
     * @param id 编号
     * @return 鸟类监测
     */
    monitorDO getmonitor(Long id);

    /**
     * 获得鸟类监测分页
     *
     * @param pageReqVO 分页查询
     * @return 鸟类监测分页
     */
    PageResult<monitorDO> getmonitorPage(monitorPageReqVO pageReqVO);

    // ==================== 子表（鸟类多样性观测-鸟体测量数据） ====================

    /**
     * 获得鸟类多样性观测-鸟体测量数据列表
     *
     * @param eventId 关联主表ID(bird_observation_event.id)
     * @return 鸟类多样性观测-鸟体测量数据列表
     */
    List<MeasurementDO> getMeasurementListByEventId(Long eventId);

    // ==================== 子表（鸟类多样性观测-样点/样线/分区观测细节） ====================

    /**
     * 获得鸟类多样性观测-样点/样线/分区观测细节列表
     *
     * @param eventId 关联主表ID(bird_observation_event.id)
     * @return 鸟类多样性观测-样点/样线/分区观测细节列表
     */
    List<SurveyDetailDO> getSurveyDetailListByEventId(Long eventId);

    // ==================== 子表（鸟类多样性观测-红外相机记录） ====================

    /**
     * 获得鸟类多样性观测-红外相机记录列表
     *
     * @param eventId 关联主表ID(bird_observation_event.id)
     * @return 鸟类多样性观测-红外相机记录列表
     */
    List<CameraTrapRecordDO> getCameraTrapRecordListByEventId(Long eventId);

    // ==================== 子表（鸟类多样性观测-声纹记录） ====================

    /**
     * 获得鸟类多样性观测-声纹记录列表
     *
     * @param eventId 关联主表ID(bird_observation_event.id)
     * @return 鸟类多样性观测-声纹记录列表
     */
    List<VoiceprintRecordDO> getVoiceprintRecordListByEventId(Long eventId);

    // ==================== 导出相关 ====================

    /**
     * 获得导出用的「主表 + 鸟体测量数据」列表
     *
     * @param pageReqVO 主表筛选条件
     * @return 导出 VO 列表
     */
    List<BirdMeasurementExportExcelVO> getMeasurementExportList(monitorPageReqVO pageReqVO);

    /**
     * 获得导出用的「主表 + 样点/样线/分区观测细节」列表
     *
     * @param pageReqVO 主表筛选条件
     * @return 导出 VO 列表
     */
    List<BirdSurveyDetailExportExcelVO> getSurveyDetailExportList(monitorPageReqVO pageReqVO);

    /**
     * 获得导出用的「主表 + 红外相机记录」列表
     *
     * @param pageReqVO 主表筛选条件
     * @return 导出 VO 列表
     */
    List<BirdCameraTrapRecordExportExcelVO> getCameraTrapRecordExportList(monitorPageReqVO pageReqVO);

    /**
     * 获得导出用的「主表 + 声纹记录」列表
     *
     * @param pageReqVO 主表筛选条件
     * @return 导出 VO 列表
     */
    List<BirdVoiceprintRecordExportExcelVO> getVoiceprintRecordExportList(monitorPageReqVO pageReqVO);

    /**
     * 批量导入鸟类监测
     *
     * @param importList 导入列表
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果
     */
    BirdMonitorImportRespVO importBirdMonitorList(List<BirdMonitorImportExcelVO> importList, boolean isUpdateSupport);

    /**
     * 导入「主表 + 鸟体测量数据」模板
     *
     * @param dataList        原始数据列表（表头->单元格值）
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果
     */
    BirdMonitorImportRespVO importMeasurementTemplate(List<Map<String, String>> dataList, boolean isUpdateSupport);

    /**
     * 导入「主表 + 红外相机记录」模板
     *
     * @param dataList        原始数据列表（表头->单元格值）
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果
     */
    BirdMonitorImportRespVO importCameraTrapTemplate(List<Map<String, String>> dataList, boolean isUpdateSupport);

    /**
     * 导入「主表 + 声纹记录」模板
     *
     * @param dataList        原始数据列表（表头->单元格值）
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果
     */
    BirdMonitorImportRespVO importVoiceprintTemplate(List<Map<String, String>> dataList, boolean isUpdateSupport);

}