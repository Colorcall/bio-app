package cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor;

import java.util.Collection;
import java.util.List;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.ObsGeneralADO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 两栖动物监测-常规观测记录（表A） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ObsGeneralAMapper extends BaseMapperX<ObsGeneralADO> {

    default List<ObsGeneralADO> selectListByEventId(Long eventId) {
        return selectList(ObsGeneralADO::getEventId, eventId);
    }

    default List<ObsGeneralADO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(ObsGeneralADO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(ObsGeneralADO::getEventId, eventId);
    }

}