package cn.iocoder.yudao.module.animal.dal.mysql.Amphibmonitor;

import java.util.Collection;
import java.util.List;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor.CameraTrapCDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 两栖动物监测-红外相机记录（表C） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface CameraTrapCMapper extends BaseMapperX<CameraTrapCDO> {

    default List<CameraTrapCDO> selectListByEventId(Long eventId) {
        return selectList(CameraTrapCDO::getEventId, eventId);
    }

    default List<CameraTrapCDO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(CameraTrapCDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(CameraTrapCDO::getEventId, eventId);
    }

}