package cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MonitorRecordSpeciesDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 兽类监测记录-物种明细 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface MonitorRecordSpeciesMapper extends BaseMapperX<MonitorRecordSpeciesDO> {

    default List<MonitorRecordSpeciesDO> selectListByRecordId(Long recordId) {
        return selectList(MonitorRecordSpeciesDO::getRecordId, recordId);
    }

    default List<MonitorRecordSpeciesDO> selectListByRecordIds(Collection<Long> recordIds) {
        if (recordIds == null || recordIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(MonitorRecordSpeciesDO::getRecordId, recordIds);
    }

    default int deleteByRecordId(Long recordId) {
        return delete(MonitorRecordSpeciesDO::getRecordId, recordId);
    }

}