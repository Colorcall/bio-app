package cn.iocoder.yudao.module.animal.dal.mysql.Fishmonitor;

import java.util.Collection;
import java.util.List;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor.ObsMarkRecapDDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鱼类监测-标记重捕（表D） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ObsMarkRecapDMapper extends BaseMapperX<ObsMarkRecapDDO> {

    default List<ObsMarkRecapDDO> selectListByEventId(Long eventId) {
        return selectList(ObsMarkRecapDDO::getEventId, eventId);
    }

    default List<ObsMarkRecapDDO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(ObsMarkRecapDDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(ObsMarkRecapDDO::getEventId, eventId);
    }

}