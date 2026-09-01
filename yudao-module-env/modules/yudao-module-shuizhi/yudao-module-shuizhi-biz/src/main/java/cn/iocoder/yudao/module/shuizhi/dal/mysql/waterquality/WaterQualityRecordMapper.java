package cn.iocoder.yudao.module.shuizhi.dal.mysql.waterquality;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo.WaterQualityRecordPageReqVO;
import cn.iocoder.yudao.module.shuizhi.dal.dataobject.waterquality.WaterQualityRecordDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WaterQualityRecordMapper extends BaseMapperX<WaterQualityRecordDO> {

    default PageResult<WaterQualityRecordDO> selectPage(WaterQualityRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<WaterQualityRecordDO>()
                .likeIfPresent(WaterQualityRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(WaterQualityRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(WaterQualityRecordDO::getId));
    }

    default java.util.List<WaterQualityRecordDO> selectList(WaterQualityRecordPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<WaterQualityRecordDO>()
                .likeIfPresent(WaterQualityRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(WaterQualityRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(WaterQualityRecordDO::getId));
    }
}
