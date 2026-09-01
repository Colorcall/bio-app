package cn.iocoder.yudao.module.animal.dal.mysql.Reptilemonitor;



import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ReptileSurveyEventDO;
import org.apache.ibatis.annotations.Mapper;
import cn.iocoder.yudao.module.animal.controller.admin.Reptilemonitor.vo.*;

/**
 * 爬行动物监测-调查活动主表（A/B/C公共信息） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ReptileSurveyEventMapper extends BaseMapperX<ReptileSurveyEventDO> {

    default PageResult<ReptileSurveyEventDO> selectPage(ReptileSurveyEventPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ReptileSurveyEventDO>()
                .eqIfPresent(ReptileSurveyEventDO::getId, reqVO.getId())
                .eqIfPresent(ReptileSurveyEventDO::getSurveyCode, reqVO.getSurveyCode())
                .eqIfPresent(ReptileSurveyEventDO::getSurveyType, reqVO.getSurveyType())
                .likeIfPresent(ReptileSurveyEventDO::getSiteName, reqVO.getSiteName())
                .eqIfPresent(ReptileSurveyEventDO::getSampleCode, reqVO.getSampleCode())
                .betweenIfPresent(ReptileSurveyEventDO::getSurveyDate, reqVO.getSurveyDate())
                .betweenIfPresent(ReptileSurveyEventDO::getStartTime, reqVO.getStartTime())
                .betweenIfPresent(ReptileSurveyEventDO::getEndTime, reqVO.getEndTime())
                .eqIfPresent(ReptileSurveyEventDO::getObservers, reqVO.getObservers())
                .eqIfPresent(ReptileSurveyEventDO::getRecorder, reqVO.getRecorder())
                .eqIfPresent(ReptileSurveyEventDO::getGpsStartLat, reqVO.getGpsStartLat())
                .eqIfPresent(ReptileSurveyEventDO::getGpsStartLon, reqVO.getGpsStartLon())
                .eqIfPresent(ReptileSurveyEventDO::getAltitudeM, reqVO.getAltitudeM())
                .eqIfPresent(ReptileSurveyEventDO::getWeather, reqVO.getWeather())
                .eqIfPresent(ReptileSurveyEventDO::getAirTempC, reqVO.getAirTempC())
                .eqIfPresent(ReptileSurveyEventDO::getWindLevel, reqVO.getWindLevel())
                .eqIfPresent(ReptileSurveyEventDO::getDisturbance, reqVO.getDisturbance())
                .eqIfPresent(ReptileSurveyEventDO::getWaterTempC, reqVO.getWaterTempC())
                .eqIfPresent(ReptileSurveyEventDO::getWaterPh, reqVO.getWaterPh())
                .eqIfPresent(ReptileSurveyEventDO::getWaterDepthM, reqVO.getWaterDepthM())
                .eqIfPresent(ReptileSurveyEventDO::getShoreVeg, reqVO.getShoreVeg())
                .betweenIfPresent(ReptileSurveyEventDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(ReptileSurveyEventDO::getId));
    }

}