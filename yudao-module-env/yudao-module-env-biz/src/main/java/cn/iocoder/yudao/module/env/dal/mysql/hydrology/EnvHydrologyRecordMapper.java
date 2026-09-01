package cn.iocoder.yudao.module.env.dal.mysql.hydrology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.env.controller.admin.hydrology.vo.EnvHydrologyRecordPageReqVO;
import cn.iocoder.yudao.module.env.dal.dataobject.hydrology.EnvHydrologyRecordDO;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface EnvHydrologyRecordMapper extends BaseMapperX<EnvHydrologyRecordDO> {

    default PageResult<EnvHydrologyRecordDO> selectPage(EnvHydrologyRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<EnvHydrologyRecordDO>()
                .eqIfPresent(EnvHydrologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(EnvHydrologyRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(EnvHydrologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(EnvHydrologyRecordDO::getId));
    }

    default java.util.List<EnvHydrologyRecordDO> selectList(EnvHydrologyRecordPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<EnvHydrologyRecordDO>()
                .eqIfPresent(EnvHydrologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(EnvHydrologyRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(EnvHydrologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(EnvHydrologyRecordDO::getId));
    }

    /**
     * 查询水文记录中去重后的站点名称列表（可选关键字模糊匹配）
     */
    default List<String> selectDistinctStationNames(String keyword) {
        LambdaQueryWrapperX<EnvHydrologyRecordDO> qw = new LambdaQueryWrapperX<EnvHydrologyRecordDO>()
                .likeIfPresent(EnvHydrologyRecordDO::getStationName, keyword);
        qw.isNotNull(EnvHydrologyRecordDO::getStationName)
          .groupBy(EnvHydrologyRecordDO::getStationName)
          .orderByAsc(EnvHydrologyRecordDO::getStationName);
        qw.select(EnvHydrologyRecordDO::getStationName);
        return this.selectObjs(qw)
                .stream().map(obj -> obj == null ? null : String.valueOf(obj))
                .filter(s -> s != null && !s.isEmpty())
                .collect(java.util.stream.Collectors.toList());
    }
}
