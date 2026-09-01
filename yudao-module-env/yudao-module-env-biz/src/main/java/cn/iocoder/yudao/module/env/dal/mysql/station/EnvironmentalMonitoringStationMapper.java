package cn.iocoder.yudao.module.env.dal.mysql.station;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.env.controller.admin.station.vo.EnvironmentalMonitoringStationPageReqVO;
import cn.iocoder.yudao.module.env.dal.dataobject.station.EnvironmentalMonitoringStationDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 环境监测站点 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface EnvironmentalMonitoringStationMapper extends BaseMapperX<EnvironmentalMonitoringStationDO> {

    default PageResult<EnvironmentalMonitoringStationDO> selectPage(EnvironmentalMonitoringStationPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<EnvironmentalMonitoringStationDO>()
                .eqIfPresent(EnvironmentalMonitoringStationDO::getId, reqVO.getId())
                .likeIfPresent(EnvironmentalMonitoringStationDO::getName, reqVO.getName())
                .eqIfPresent(EnvironmentalMonitoringStationDO::getStationType, reqVO.getStationType())
                .eqIfPresent(EnvironmentalMonitoringStationDO::getStatus, reqVO.getStatus())
                .likeIfPresent(EnvironmentalMonitoringStationDO::getLocation, reqVO.getLocation())
                .betweenIfPresent(EnvironmentalMonitoringStationDO::getUsageDate, reqVO.getUsageDate())
                .betweenIfPresent(EnvironmentalMonitoringStationDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(EnvironmentalMonitoringStationDO::getId));
    }

    default List<EnvironmentalMonitoringStationDO> selectList(EnvironmentalMonitoringStationPageReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<EnvironmentalMonitoringStationDO>()
                .eqIfPresent(EnvironmentalMonitoringStationDO::getId, reqVO.getId())
                .likeIfPresent(EnvironmentalMonitoringStationDO::getName, reqVO.getName())
                .eqIfPresent(EnvironmentalMonitoringStationDO::getStationType, reqVO.getStationType())
                .eqIfPresent(EnvironmentalMonitoringStationDO::getStatus, reqVO.getStatus())
                .likeIfPresent(EnvironmentalMonitoringStationDO::getLocation, reqVO.getLocation())
                .betweenIfPresent(EnvironmentalMonitoringStationDO::getUsageDate, reqVO.getUsageDate())
                .betweenIfPresent(EnvironmentalMonitoringStationDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(EnvironmentalMonitoringStationDO::getId));
    }

    /**
     * 根据名称与类型查询唯一站点
     */
    default EnvironmentalMonitoringStationDO selectByNameAndType(String name, String stationType) {
        return selectOne(new LambdaQueryWrapperX<EnvironmentalMonitoringStationDO>()
                .eq(EnvironmentalMonitoringStationDO::getName, name)
                .eq(EnvironmentalMonitoringStationDO::getStationType, stationType)
                .last("LIMIT 1"));
    }

}
