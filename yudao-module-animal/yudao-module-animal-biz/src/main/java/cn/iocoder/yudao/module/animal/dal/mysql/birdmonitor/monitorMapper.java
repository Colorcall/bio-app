package cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo.monitorPageReqVO;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.monitorDO;
import org.apache.ibatis.annotations.Mapper;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.monitorDO;

/**
 * 鸟类监测 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface monitorMapper extends BaseMapperX<monitorDO> {

    default PageResult<monitorDO> selectPage(monitorPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<monitorDO>()
                .eqIfPresent(monitorDO::getId, reqVO.getId())
                .betweenIfPresent(monitorDO::getEventDate, reqVO.getEventDate())
                .eqIfPresent(monitorDO::getObserver, reqVO.getObserver())
                .likeIfPresent(monitorDO::getLocationName, reqVO.getLocationName())
                .eqIfPresent(monitorDO::getLongitude, reqVO.getLongitude())
                .eqIfPresent(monitorDO::getLatitude, reqVO.getLatitude())
                .eqIfPresent(monitorDO::getAltitude, reqVO.getAltitude())
                .eqIfPresent(monitorDO::getWeather, reqVO.getWeather())
                .eqIfPresent(monitorDO::getTemperature, reqVO.getTemperature())
                .eqIfPresent(monitorDO::getObservationGoal, reqVO.getObservationGoal())
                .eqIfPresent(monitorDO::getObservationMethod, reqVO.getObservationMethod())
                .eqIfPresent(monitorDO::getReportId, reqVO.getReportId())
                .eqIfPresent(monitorDO::getNotes, reqVO.getNotes())
                .betweenIfPresent(monitorDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(monitorDO::getId));
    }

}