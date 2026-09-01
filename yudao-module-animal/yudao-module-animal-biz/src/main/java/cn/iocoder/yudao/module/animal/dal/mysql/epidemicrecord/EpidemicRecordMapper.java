package cn.iocoder.yudao.module.animal.dal.mysql.epidemicrecord;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicrecord.EpidemicRecordDO;
import org.apache.ibatis.annotations.Mapper;
import cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo.*;

/**
 * 疫源疫病监测记录 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface EpidemicRecordMapper extends BaseMapperX<EpidemicRecordDO> {

    default PageResult<EpidemicRecordDO> selectPage(EpidemicRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<EpidemicRecordDO>()
                .eqIfPresent(EpidemicRecordDO::getStationId, reqVO.getStationId())
                .betweenIfPresent(EpidemicRecordDO::getMonitorDate, reqVO.getMonitorDate())
                .likeIfPresent(EpidemicRecordDO::getSpeciesName, reqVO.getSpeciesName())
                .eqIfPresent(EpidemicRecordDO::getPopulationCount, reqVO.getPopulationCount())
                .eqIfPresent(EpidemicRecordDO::getLongitude, reqVO.getLongitude())
                .eqIfPresent(EpidemicRecordDO::getLatitude, reqVO.getLatitude())
                .eqIfPresent(EpidemicRecordDO::getEcoFeatures, reqVO.getEcoFeatures())
                .eqIfPresent(EpidemicRecordDO::getMonitorUser, reqVO.getMonitorUser())
                .eqIfPresent(EpidemicRecordDO::getPatrolRoute, reqVO.getPatrolRoute())
                .eqIfPresent(EpidemicRecordDO::getNotes, reqVO.getNotes())
                .eqIfPresent(EpidemicRecordDO::getAttachmentUrls, reqVO.getAttachmentUrls())
                .betweenIfPresent(EpidemicRecordDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(EpidemicRecordDO::getId));
    }

}