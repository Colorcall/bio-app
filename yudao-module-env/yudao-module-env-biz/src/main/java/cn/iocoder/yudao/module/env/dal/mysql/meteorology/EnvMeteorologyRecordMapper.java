package cn.iocoder.yudao.module.env.dal.mysql.meteorology;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.env.controller.admin.meteorology.vo.EnvMeteorologyRecordPageReqVO;
import cn.iocoder.yudao.module.env.dal.dataobject.meteorology.EnvMeteorologyRecordDO;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface EnvMeteorologyRecordMapper extends BaseMapperX<EnvMeteorologyRecordDO> {

    default PageResult<EnvMeteorologyRecordDO> selectPage(EnvMeteorologyRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<EnvMeteorologyRecordDO>()
                .eqIfPresent(EnvMeteorologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(EnvMeteorologyRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(EnvMeteorologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(EnvMeteorologyRecordDO::getId));
    }

    default java.util.List<EnvMeteorologyRecordDO> selectList(EnvMeteorologyRecordPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<EnvMeteorologyRecordDO>()
                .eqIfPresent(EnvMeteorologyRecordDO::getStationPkId, reqVO.getStationPkId())
                .likeIfPresent(EnvMeteorologyRecordDO::getStationName, reqVO.getStationName())
                .betweenIfPresent(EnvMeteorologyRecordDO::getRecordDate, reqVO.getRecordDate())
                .orderByDesc(EnvMeteorologyRecordDO::getId));
    }

    /**
     * 查询气象记录中去重后的站点名称列表（可选关键字模糊匹配）
     */
    default List<String> selectDistinctStationNames(String keyword) {
        LambdaQueryWrapperX<EnvMeteorologyRecordDO> qw = new LambdaQueryWrapperX<EnvMeteorologyRecordDO>()
                .likeIfPresent(EnvMeteorologyRecordDO::getStationName, keyword);
        // 注意：先调用 X 系列方法，再调用 MyBatis-Plus 原生方法，避免类型回退
        qw.isNotNull(EnvMeteorologyRecordDO::getStationName)
          .groupBy(EnvMeteorologyRecordDO::getStationName)
          .orderByAsc(EnvMeteorologyRecordDO::getStationName);
        qw.select(EnvMeteorologyRecordDO::getStationName);
        return this.selectObjs(qw)
            .stream().map(obj -> obj == null ? null : String.valueOf(obj)).filter(s -> s != null && !s.isEmpty()).collect(java.util.stream.Collectors.toList());
    }
}
