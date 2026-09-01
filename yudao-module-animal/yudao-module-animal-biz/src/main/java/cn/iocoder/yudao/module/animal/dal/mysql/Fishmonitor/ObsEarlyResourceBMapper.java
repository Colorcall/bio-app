package cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor;

import java.util.Collection;
import java.util.List;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsEarlyResourceBDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鱼类监测-早期资源（鱼卵仔鱼，表B） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ObsEarlyResourceBMapper extends BaseMapperX<ObsEarlyResourceBDO> {

    default List<ObsEarlyResourceBDO> selectListByEventId(Long eventId) {
        return selectList(ObsEarlyResourceBDO::getEventId, eventId);
    }

    default List<ObsEarlyResourceBDO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(ObsEarlyResourceBDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(ObsEarlyResourceBDO::getEventId, eventId);
    }

}