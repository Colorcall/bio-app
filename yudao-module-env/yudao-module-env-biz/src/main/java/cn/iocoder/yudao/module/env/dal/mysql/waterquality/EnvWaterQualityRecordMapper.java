package cn.iocoder.yudao.module.env.dal.mysql.waterquality;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.env.controller.admin.waterquality.vo.EnvWaterQualityRecordPageReqVO;
import cn.iocoder.yudao.module.env.dal.dataobject.waterquality.EnvWaterQualityRecordDO;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface EnvWaterQualityRecordMapper extends BaseMapperX<EnvWaterQualityRecordDO> {

    default PageResult<EnvWaterQualityRecordDO> selectPage(EnvWaterQualityRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<EnvWaterQualityRecordDO>()
                .eqIfPresent(EnvWaterQualityRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(EnvWaterQualityRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(EnvWaterQualityRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(EnvWaterQualityRecordDO::getId));
    }

    default java.util.List<EnvWaterQualityRecordDO> selectList(EnvWaterQualityRecordPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<EnvWaterQualityRecordDO>()
                .eqIfPresent(EnvWaterQualityRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(EnvWaterQualityRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(EnvWaterQualityRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(EnvWaterQualityRecordDO::getId));
    }

    /**
     * 查询水质记录中去重后的站点名称列表（可选关键字模糊匹配）
     */
    default List<String> selectDistinctStationNames(String keyword) {
        LambdaQueryWrapperX<EnvWaterQualityRecordDO> qw = new LambdaQueryWrapperX<EnvWaterQualityRecordDO>()
                .likeIfPresent(EnvWaterQualityRecordDO::getStationName, keyword);
        qw.isNotNull(EnvWaterQualityRecordDO::getStationName)
          .groupBy(EnvWaterQualityRecordDO::getStationName)
          .orderByAsc(EnvWaterQualityRecordDO::getStationName);
        qw.select(EnvWaterQualityRecordDO::getStationName);
        return this.selectObjs(qw)
                .stream().map(obj -> obj == null ? null : String.valueOf(obj))
                .filter(s -> s != null && !s.isEmpty())
                .collect(java.util.stream.Collectors.toList());
    }
}
