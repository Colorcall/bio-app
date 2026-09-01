package cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.SurveyDetailDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鸟类多样性观测-样点/样线/分区观测细节 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface SurveyDetailMapper extends BaseMapperX<SurveyDetailDO> {

    default List<SurveyDetailDO> selectListByEventId(Long eventId) {
        return selectList(SurveyDetailDO::getEventId, eventId);
    }

    default List<SurveyDetailDO> selectListByEventIds(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(SurveyDetailDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(SurveyDetailDO::getEventId, eventId);
    }

}