package cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.MeasurementDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鸟类多样性观测-鸟体测量数据 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface MeasurementMapper extends BaseMapperX<MeasurementDO> {

    default List<MeasurementDO> selectListByEventId(Long eventId) {
        return selectList(MeasurementDO::getEventId, eventId);
    }

    default List<MeasurementDO> selectListByEventIds(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(MeasurementDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(MeasurementDO::getEventId, eventId);
    }

}