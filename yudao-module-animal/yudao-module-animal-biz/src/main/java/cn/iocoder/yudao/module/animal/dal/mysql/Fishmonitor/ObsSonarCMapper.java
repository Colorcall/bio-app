package cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor;

import java.util.Collection;
import java.util.List;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsSonarCDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鱼类监测-声呐探测（表C） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ObsSonarCMapper extends BaseMapperX<ObsSonarCDO> {

    default List<ObsSonarCDO> selectListByEventId(Long eventId) {
        return selectList(ObsSonarCDO::getEventId, eventId);
    }

    default List<ObsSonarCDO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(ObsSonarCDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(ObsSonarCDO::getEventId, eventId);
    }

}