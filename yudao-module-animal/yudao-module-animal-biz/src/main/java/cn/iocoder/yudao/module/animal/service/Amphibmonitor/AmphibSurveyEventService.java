package cn.iocoder.yudao.module.animal.service.Amphibmonitor;

import java.util.Collection;
import java.util.List;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.AmphibSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.CameraTrapCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsGeneralADO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsMarkRecapBDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;

/**
 * 两栖动物监测-调查活动主表（A/B/C公共信息） Service 接口
 *
 * @author 芋道源码
 */
public interface AmphibSurveyEventService {

    /**
     * 创建两栖动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createSurveyEvent(@Valid AmphibSurveyEventSaveReqVO createReqVO);

    /**
     * 更新两栖动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param updateReqVO 更新信息
     */
    void updateSurveyEvent(@Valid AmphibSurveyEventSaveReqVO updateReqVO);

    /**
     * 删除两栖动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param id 编号
     */
    void deleteSurveyEvent(Long id);

    /**
     * 获得两栖动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param id 编号
     * @return 两栖动物监测-调查活动主表（A/B/C公共信息）
     */
    AmphibSurveyEventDO getSurveyEvent(Long id);

    /**
     * 获得两栖动物监测-调查活动主表（A/B/C公共信息）分页
     *
     * @param pageReqVO 分页查询
     * @return 两栖动物监测-调查活动主表（A/B/C公共信息）分页
     */
    PageResult<AmphibSurveyEventDO> getSurveyEventPage(AmphibSurveyEventPageReqVO pageReqVO);

    /**
     * 获得两栖动物监测-调查活动主表（A/B/C公共信息）列表（基于活动ID集合）
     *
     * @param ids 活动ID列表
     * @return 两栖动物监测-调查活动主表（A/B/C公共信息）列表
     */
    List<AmphibSurveyEventDO> getSurveyEventListByIds(List<Long> ids);

    // ==================== 子表（两栖动物监测-红外相机记录（表C）） ====================

    /**
     * 获得两栖动物监测-红外相机记录（表C）列表
     *
     * @param eventId 关联主表ID(amphib_survey_event.id)
     * @return 两栖动物监测-红外相机记录（表C）列表
     */
    List<CameraTrapCDO> getCameraTrapCListByEventId(Long eventId);

    List<CameraTrapCDO> getCameraTrapCListByEventIds(Collection<Long> eventIds);

    // ==================== 子表（两栖动物监测-常规观测记录（表A）） ====================

    /**
     * 获得两栖动物监测-常规观测记录（表A）列表
     *
     * @param eventId 关联主表ID(amphib_survey_event.id)
     * @return 两栖动物监测-常规观测记录（表A）列表
     */
    List<ObsGeneralADO> getObsGeneralAListByEventId(Long eventId);

    List<ObsGeneralADO> getObsGeneralAListByEventIds(Collection<Long> eventIds);

    // ==================== 子表（两栖动物监测-标记重捕记录（表B）） ====================

    /**
     * 获得两栖动物监测-标记重捕记录（表B）列表
     *
     * @param eventId 关联主表ID(amphib_survey_event.id)
     * @return 两栖动物监测-标记重捕记录（表B）列表
     */
    List<ObsMarkRecapBDO> getObsMarkRecapBListByEventId(Long eventId);

    List<ObsMarkRecapBDO> getObsMarkRecapBListByEventIds(Collection<Long> eventIds);

    AmphibSurveyEventImportRespVO importObsGeneralAList(List<AmphibObsGeneralAImportExcelVO> importList,
                                                       boolean isUpdateSupport);

    AmphibSurveyEventImportRespVO importObsMarkRecapBList(List<AmphibObsMarkRecapBImportExcelVO> importList,
                                                          boolean isUpdateSupport);

    AmphibSurveyEventImportRespVO importCameraTrapCList(List<AmphibCameraTrapCImportExcelVO> importList,
                                                        boolean isUpdateSupport);

}