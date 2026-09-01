package cn.iocoder.yudao.module.animal.service.Fishmonitor;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.FishSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsEarlyResourceBDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsMarkRecapDDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsSonarCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsAdultCatchADO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

/**
 * 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） Service 接口
 *
 * @author 芋道源码
 */
public interface FishSurveyEventService {

    /**
     * 创建鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createSurveyEvent(@Valid FishSurveyEventSaveReqVO createReqVO);

    /**
     * 更新鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
     *
     * @param updateReqVO 更新信息
     */
    void updateSurveyEvent(@Valid FishSurveyEventSaveReqVO updateReqVO);

    /**
     * 删除鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
     *
     * @param id 编号
     */
    void deleteSurveyEvent(Long id);

    /**
     * 获得鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
     *
     * @param id 编号
     * @return 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）
     */
    FishSurveyEventDO getSurveyEvent(Long id);

    /**
     * 获得鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）分页
     *
     * @param pageReqVO 分页查询
     * @return 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）分页
     */
    PageResult<FishSurveyEventDO> getSurveyEventPage(FishSurveyEventPageReqVO pageReqVO);

    /**
     * 获得鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）列表（基于活动ID集合）
     *
     * @param ids 活动ID列表
     * @return 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）列表
     */
    List<FishSurveyEventDO> getSurveyEventListByIds(List<Long> ids);

    /**
     * 获得鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）列表（用于勾选导出）
     *
     * @param ids 活动ID列表
     * @return 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数）列表
     */
    List<FishSurveyEventDO> getSurveyEventListForExportByIds(List<Long> ids);

    // ==================== 子表（鱼类监测-早期资源（鱼卵仔鱼，表B）） ====================

    /**
     * 获得鱼类监测-早期资源（鱼卵仔鱼，表B）列表
     *
     * @param eventId 关联主表ID(fish_survey_event.id)
     * @return 鱼类监测-早期资源（鱼卵仔鱼，表B）列表
     */
    List<ObsEarlyResourceBDO> getObsEarlyResourceBListByEventId(Long eventId);

    List<ObsEarlyResourceBDO> getObsEarlyResourceBListByEventIds(Collection<Long> eventIds);

    // ==================== 子表（鱼类监测-标记重捕（表D）） ====================

    /**
     * 获得鱼类监测-标记重捕（表D）列表
     *
     * @param eventId 关联主表ID(fish_survey_event.id)
     * @return 鱼类监测-标记重捕（表D）列表
     */
    List<ObsMarkRecapDDO> getObsMarkRecapDListByEventId(Long eventId);

    List<ObsMarkRecapDDO> getObsMarkRecapDListByEventIds(Collection<Long> eventIds);

    // ==================== 子表（鱼类监测-声呐探测（表C）） ====================

    /**
     * 获得鱼类监测-声呐探测（表C）列表
     *
     * @param eventId 关联主表ID(fish_survey_event.id)
     * @return 鱼类监测-声呐探测（表C）列表
     */
    List<ObsSonarCDO> getObsSonarCListByEventId(Long eventId);

    List<ObsSonarCDO> getObsSonarCListByEventIds(Collection<Long> eventIds);

    // ==================== 子表（鱼类监测-渔获物与生物学测量（表A）） ====================

    /**
     * 获得鱼类监测-渔获物与生物学测量（表A）列表
     *
     * @param eventId 关联主表ID(fish_survey_event.id)
     * @return 鱼类监测-渔获物与生物学测量（表A）列表
     */
    List<ObsAdultCatchADO> getObsAdultCatchAListByEventId(Long eventId);

    List<ObsAdultCatchADO> getObsAdultCatchAListByEventIds(Collection<Long> eventIds);

    FishSurveyEventImportRespVO importAdultCatchAList(List<FishAdultCatchAImportExcelVO> importList,
                                                      boolean isUpdateSupport);

    FishSurveyEventImportRespVO importEarlyResourceBList(List<FishEarlyResourceBImportExcelVO> importList,
                                                         boolean isUpdateSupport);

    FishSurveyEventImportRespVO importSonarCList(List<FishSonarCImportExcelVO> importList,
                                                 boolean isUpdateSupport);

    FishSurveyEventImportRespVO importMarkRecapDList(List<FishMarkRecapDImportExcelVO> importList,
                                                     boolean isUpdateSupport);

}