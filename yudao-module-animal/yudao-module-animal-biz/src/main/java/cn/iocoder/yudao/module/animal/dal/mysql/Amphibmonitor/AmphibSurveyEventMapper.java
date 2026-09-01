package cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.AmphibSurveyEventDO;
import org.apache.ibatis.annotations.Mapper;
import cn.iocoder.yudao.module.animal.controller.admin.Amphibmonitor.vo.*;

/**
 * 两栖动物监测-调查活动主表（A/B/C公共信息） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface AmphibSurveyEventMapper extends BaseMapperX<AmphibSurveyEventDO> {

    default PageResult<AmphibSurveyEventDO> selectPage(AmphibSurveyEventPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AmphibSurveyEventDO>()
                .eqIfPresent(AmphibSurveyEventDO::getId, reqVO.getId())
                .eqIfPresent(AmphibSurveyEventDO::getSurveyCode, reqVO.getSurveyCode())
                .eqIfPresent(AmphibSurveyEventDO::getSurveyType, reqVO.getSurveyType())
                .likeIfPresent(AmphibSurveyEventDO::getSiteName, reqVO.getSiteName())
                .eqIfPresent(AmphibSurveyEventDO::getSampleCode, reqVO.getSampleCode())
                .betweenIfPresent(AmphibSurveyEventDO::getSurveyDate, reqVO.getSurveyDate())
                .betweenIfPresent(AmphibSurveyEventDO::getStartTime, reqVO.getStartTime())
                .betweenIfPresent(AmphibSurveyEventDO::getEndTime, reqVO.getEndTime())
                .eqIfPresent(AmphibSurveyEventDO::getObservers, reqVO.getObservers())
                .eqIfPresent(AmphibSurveyEventDO::getRecorder, reqVO.getRecorder())
                .eqIfPresent(AmphibSurveyEventDO::getGpsStartLat, reqVO.getGpsStartLat())
                .eqIfPresent(AmphibSurveyEventDO::getGpsStartLon, reqVO.getGpsStartLon())
                .eqIfPresent(AmphibSurveyEventDO::getGpsEndLat, reqVO.getGpsEndLat())
                .eqIfPresent(AmphibSurveyEventDO::getGpsEndLon, reqVO.getGpsEndLon())
                .eqIfPresent(AmphibSurveyEventDO::getAltitudeM, reqVO.getAltitudeM())
                .eqIfPresent(AmphibSurveyEventDO::getWeather, reqVO.getWeather())
                .eqIfPresent(AmphibSurveyEventDO::getAirTempC, reqVO.getAirTempC())
                .eqIfPresent(AmphibSurveyEventDO::getHumidityPercent, reqVO.getHumidityPercent())
                .eqIfPresent(AmphibSurveyEventDO::getWaterTempC, reqVO.getWaterTempC())
                .eqIfPresent(AmphibSurveyEventDO::getWaterPh, reqVO.getWaterPh())
                .eqIfPresent(AmphibSurveyEventDO::getWaterDepthCm, reqVO.getWaterDepthCm())
                .eqIfPresent(AmphibSurveyEventDO::getHabitatType, reqVO.getHabitatType())
                .eqIfPresent(AmphibSurveyEventDO::getShoreVegType, reqVO.getShoreVegType())
                .eqIfPresent(AmphibSurveyEventDO::getDisturbance, reqVO.getDisturbance())
                .betweenIfPresent(AmphibSurveyEventDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(AmphibSurveyEventDO::getId));
    }

}