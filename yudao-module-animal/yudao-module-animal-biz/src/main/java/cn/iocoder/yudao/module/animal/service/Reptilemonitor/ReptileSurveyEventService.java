package cn.iocoder.yudao.module.animal.service.Reptilemonitor;

import java.util.*;
import javax.validation.*;
import cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor.vo.*;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ReptileSurveyEventDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.CameraTrapCDO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsGeneralADO;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsRecaptureBDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

/**
 * 爬行动物监测-调查活动主表（A/B/C公共信息） Service 接口
 *
 * @author 芋道源码
 */
public interface ReptileSurveyEventService {

    /**
     * 创建爬行动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createSurveyEvent(@Valid ReptileSurveyEventSaveReqVO createReqVO);

    /**
     * 更新爬行动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param updateReqVO 更新信息
     */
    void updateSurveyEvent(@Valid ReptileSurveyEventSaveReqVO updateReqVO);

    /**
     * 删除爬行动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param id 编号
     */
    void deleteSurveyEvent(Long id);

    /**
     * 获得爬行动物监测-调查活动主表（A/B/C公共信息）
     *
     * @param id 编号
     * @return 爬行动物监测-调查活动主表（A/B/C公共信息）
     */
    ReptileSurveyEventDO getSurveyEvent(Long id);

    /**
     * 获得爬行动物监测-调查活动主表（A/B/C公共信息）分页
     *
     * @param pageReqVO 分页查询
     * @return 爬行动物监测-调查活动主表（A/B/C公共信息）分页
     */
    PageResult<ReptileSurveyEventDO> getSurveyEventPage(ReptileSurveyEventPageReqVO pageReqVO);

    /**
     * 获得爬行动物监测-调查活动主表（A/B/C公共信息）列表（基于活动ID集合）
     *
     * @param ids 活动ID列表
     * @return 爬行动物监测-调查活动主表（A/B/C公共信息）列表
     */
    List<ReptileSurveyEventDO> getSurveyEventListByIds(List<Long> ids);

    // ==================== 子表（爬行动物监测-红外相机记录（表C）） ====================

    /**
     * 获得爬行动物监测-红外相机记录（表C）列表
     *
     * @param eventId 关联主表ID(reptile_survey_event.id)
     * @return 爬行动物监测-红外相机记录（表C）列表
     */
    List<CameraTrapCDO> getCameraTrapCListByEventId(Long eventId);

    List<CameraTrapCDO> getCameraTrapCListByEventIds(Collection<Long> eventIds);

    // ==================== 子表（爬行动物监测-常规观测记录（表A）） ====================

    /**
     * 获得爬行动物监测-常规观测记录（表A）列表
     *
     * @param eventId 关联主表ID(reptile_survey_event.id)
     * @return 爬行动物监测-常规观测记录（表A）列表
     */
    List<ObsGeneralADO> getObsGeneralAListByEventId(Long eventId);

    List<ObsGeneralADO> getObsGeneralAListByEventIds(Collection<Long> eventIds);

    // ==================== 子表（爬行动物监测-标记重捕记录（表B）） ====================

    /**
     * 获得爬行动物监测-标记重捕记录（表B）列表
     *
     * @param eventId 关联主表ID(reptile_survey_event.id)
     * @return 爬行动物监测-标记重捕记录（表B）列表
     */
    List<ObsRecaptureBDO> getObsRecaptureBListByEventId(Long eventId);

    List<ObsRecaptureBDO> getObsRecaptureBListByEventIds(Collection<Long> eventIds);

    ReptileSurveyEventImportRespVO importObsGeneralAList(List<ReptileObsGeneralAImportExcelVO> importList,
                                                        boolean isUpdateSupport);

    ReptileSurveyEventImportRespVO importObsRecaptureBList(List<ReptileObsRecaptureBImportExcelVO> importList,
                                                           boolean isUpdateSupport);

    ReptileSurveyEventImportRespVO importCameraTrapCList(List<ReptileCameraTrapCImportExcelVO> importList,
                                                         boolean isUpdateSupport);

}