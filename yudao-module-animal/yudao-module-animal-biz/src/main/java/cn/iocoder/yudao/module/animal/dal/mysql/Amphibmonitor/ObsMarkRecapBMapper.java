package cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor;

import java.util.Collection;
import java.util.List;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsMarkRecapBDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 两栖动物监测-标记重捕记录（表B） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ObsMarkRecapBMapper extends BaseMapperX<ObsMarkRecapBDO> {

    default List<ObsMarkRecapBDO> selectListByEventId(Long eventId) {
        return selectList(ObsMarkRecapBDO::getEventId, eventId);
    }

    default List<ObsMarkRecapBDO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(ObsMarkRecapBDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(ObsMarkRecapBDO::getEventId, eventId);
    }

}