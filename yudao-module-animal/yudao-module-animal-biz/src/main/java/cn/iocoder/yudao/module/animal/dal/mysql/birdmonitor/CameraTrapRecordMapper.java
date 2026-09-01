package cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.CameraTrapRecordDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鸟类多样性观测-红外相机记录 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface CameraTrapRecordMapper extends BaseMapperX<CameraTrapRecordDO> {

    default List<CameraTrapRecordDO> selectListByEventId(Long eventId) {
        return selectList(CameraTrapRecordDO::getEventId, eventId);
    }

    default List<CameraTrapRecordDO> selectListByEventIds(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(CameraTrapRecordDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(CameraTrapRecordDO::getEventId, eventId);
    }

}