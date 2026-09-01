package cn.iocoder.yudao.module.animal.dal.mysql.birdmonitor;

import java.util.*;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor.VoiceprintRecordDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 鸟类多样性观测-声纹记录 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface VoiceprintRecordMapper extends BaseMapperX<VoiceprintRecordDO> {

    default List<VoiceprintRecordDO> selectListByEventId(Long eventId) {
        return selectList(VoiceprintRecordDO::getEventId, eventId);
    }

    default List<VoiceprintRecordDO> selectListByEventIds(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(VoiceprintRecordDO::getEventId, eventIds);
    }

    default int deleteByEventId(Long eventId) {
        return delete(VoiceprintRecordDO::getEventId, eventId);
    }

}
