package cn.iocoder.yudao.module.animal.dal.mysql.mammalmonitor;

import java.util.*;
import java.util.Collection;
import java.util.Collections;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor.MammalCameraTrapDO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 兽类监测-红外相机记录 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface MammalCameraTrapMapper extends BaseMapperX<MammalCameraTrapDO> {

    default List<MammalCameraTrapDO> selectListByRecordId(Long recordId) {
        return selectList(MammalCameraTrapDO::getRecordId, recordId);
    }

    default List<MammalCameraTrapDO> selectListByRecordIds(Collection<Long> recordIds) {
        if (recordIds == null || recordIds.isEmpty()) {
            return Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapper<MammalCameraTrapDO>()
                .in(MammalCameraTrapDO::getRecordId, recordIds));
    }

    default int deleteByRecordId(Long recordId) {
        return delete(MammalCameraTrapDO::getRecordId, recordId);
    }

}
