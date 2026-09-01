package cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.FishSurveyEventDO;
import org.apache.ibatis.annotations.Mapper;
import cn.iocoder.yudao.module.animal.controller.admin.Fishmonitor.vo.*;

/**
 * 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface FishSurveyEventMapper extends BaseMapperX<FishSurveyEventDO> {

    default PageResult<FishSurveyEventDO> selectPage(FishSurveyEventPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<FishSurveyEventDO>()
                .eqIfPresent(FishSurveyEventDO::getId, reqVO.getId())
                .eqIfPresent(FishSurveyEventDO::getSurveyCode, reqVO.getSurveyCode())
                .eqIfPresent(FishSurveyEventDO::getSurveyType, reqVO.getSurveyType())
                .eqIfPresent(FishSurveyEventDO::getWaterBody, reqVO.getWaterBody())
                .likeIfPresent(FishSurveyEventDO::getSectionName, reqVO.getSectionName())
                .betweenIfPresent(FishSurveyEventDO::getSurveyDate, reqVO.getSurveyDate())
                .eqIfPresent(FishSurveyEventDO::getTimeStart, reqVO.getTimeStart())
                .eqIfPresent(FishSurveyEventDO::getObservers, reqVO.getObservers())
                .eqIfPresent(FishSurveyEventDO::getGpsLat, reqVO.getGpsLat())
                .eqIfPresent(FishSurveyEventDO::getGpsLon, reqVO.getGpsLon())
                .eqIfPresent(FishSurveyEventDO::getAltitudeM, reqVO.getAltitudeM())
                .eqIfPresent(FishSurveyEventDO::getWeather, reqVO.getWeather())
                .eqIfPresent(FishSurveyEventDO::getWaterTempC, reqVO.getWaterTempC())
                .eqIfPresent(FishSurveyEventDO::getPhValue, reqVO.getPhValue())
                .eqIfPresent(FishSurveyEventDO::getDoValue, reqVO.getDoValue())
                .eqIfPresent(FishSurveyEventDO::getTransparencyCm, reqVO.getTransparencyCm())
                .eqIfPresent(FishSurveyEventDO::getConductivityUsCm, reqVO.getConductivityUsCm())
                .eqIfPresent(FishSurveyEventDO::getSubstrateType, reqVO.getSubstrateType())
                .eqIfPresent(FishSurveyEventDO::getHabitatDesc, reqVO.getHabitatDesc())
                .betweenIfPresent(FishSurveyEventDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(FishSurveyEventDO::getId));
    }

}