package cn.iocoder.yudao.module.meteorology.dal.mysql;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.meteorology.controller.admin.vo.MeteorologyRecordPageReqVO;
import cn.iocoder.yudao.module.meteorology.dal.dataobject.MeteorologyRecordDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

/**
 * 气象监测记录 Mapper
 */
@Mapper
@Component("meteorologyNewRecordMapper")
public interface MeteorologyRecordMapper extends BaseMapperX<MeteorologyRecordDO> {

    default PageResult<MeteorologyRecordDO> selectPage(MeteorologyRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<MeteorologyRecordDO>()
                .eqIfPresent(MeteorologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .betweenIfPresent(MeteorologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .likeIfPresent(MeteorologyRecordDO::getStationName, reqVO.getStationName())
                .eqIfPresent(MeteorologyRecordDO::getStationId, reqVO.getStationId())
                .orderByDesc(MeteorologyRecordDO::getRecordDate));
    }

    default java.util.List<MeteorologyRecordDO> selectList(MeteorologyRecordPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<MeteorologyRecordDO>()
                .eqIfPresent(MeteorologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .betweenIfPresent(MeteorologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .likeIfPresent(MeteorologyRecordDO::getStationName, reqVO.getStationName())
                .eqIfPresent(MeteorologyRecordDO::getStationId, reqVO.getStationId())
                .orderByDesc(MeteorologyRecordDO::getId));
    }
}
