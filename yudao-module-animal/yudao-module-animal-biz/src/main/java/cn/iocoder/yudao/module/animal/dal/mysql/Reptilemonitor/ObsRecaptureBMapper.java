package cn.iocoder.yudao.module.animal.dal.mysql.Reptilemonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsRecaptureBDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 爬行动物监测-标记重捕记录（表B） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ObsRecaptureBMapper extends BaseMapperX<ObsRecaptureBDO> {

    default List<ObsRecaptureBDO> selectListByEventId(Long eventId) {
        return selectList(ObsRecaptureBDO::getEventId, eventId);
    }

    default List<ObsRecaptureBDO> selectListByEventIds(Collection<Long> eventIds) {
        return selectList(ObsRecaptureBDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(ObsRecaptureBDO::getEventId, eventId);
    }

}