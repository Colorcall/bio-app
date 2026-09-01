package cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor;

import java.util.Collection;
import java.util.List;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsAdultCatchADO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鱼类监测-渔获物与生物学测量（表A） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ObsAdultCatchAMapper extends BaseMapperX<ObsAdultCatchADO> {

    default List<ObsAdultCatchADO> selectListByEventId(Long eventId) {
        return selectList(ObsAdultCatchADO::getEventId, eventId);
    }

    default List<ObsAdultCatchADO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(ObsAdultCatchADO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(ObsAdultCatchADO::getEventId, eventId);
    }

}