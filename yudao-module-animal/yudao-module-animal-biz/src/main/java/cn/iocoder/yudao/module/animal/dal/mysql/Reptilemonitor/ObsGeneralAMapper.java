package cn.iocoder.yudao.module.animal.dal.mysql.Reptilemonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor.ObsGeneralADO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 爬行动物监测-常规观测记录（表A） Mapper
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