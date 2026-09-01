package cn.iocoder.yudao.module.sw.dal.mysql.hydrology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo.HydrologyRecordPageReqVO;
import cn.iocoder.yudao.module.sw.dal.dataobject.hydrology.HydrologyRecordDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 水文监测记录 Mapper
 */
@Mapper
public interface HydrologyRecordMapper extends BaseMapperX<HydrologyRecordDO> {

    default PageResult<HydrologyRecordDO> selectPage(HydrologyRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<HydrologyRecordDO>()
                .eqIfPresent(HydrologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(HydrologyRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(HydrologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(HydrologyRecordDO::getRecordDate));
    }

    default java.util.List<HydrologyRecordDO> selectList(HydrologyRecordPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<HydrologyRecordDO>()
                .eqIfPresent(HydrologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(HydrologyRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(HydrologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(HydrologyRecordDO::getId));
    }
}
