package cn.iocoder.yudao.module.animal.dal.mysql.nestrecord;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.nestrecord.NestRecordDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo.*;

/**
 * 单巢监测记录 Mapper
 *
 * @author Antigravity
 */
@Mapper
public interface NestRecordMapper extends BaseMapperX<NestRecordDO> {

    default PageResult<NestRecordDO> selectPage(NestRecordPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<NestRecordDO>()
                .eqIfPresent(NestRecordDO::getNestId, reqVO.getNestId())
                .eqIfPresent(NestRecordDO::getMonitorYear, reqVO.getMonitorYear())
                .likeIfPresent(NestRecordDO::getSpecies, reqVO.getSpecies())
                .eqIfPresent(NestRecordDO::getBreedingResult, reqVO.getBreedingResult())
                .orderByDesc(NestRecordDO::getMonitorYear)
                .orderByDesc(NestRecordDO::getId));
    }

    default List<NestRecordDO> selectListByNestId(Long nestId) {
        return selectList(new LambdaQueryWrapperX<NestRecordDO>()
                .eq(NestRecordDO::getNestId, nestId)
                .orderByDesc(NestRecordDO::getMonitorYear));
    }

    default NestRecordDO selectByTaskId(Long taskId) {
        return selectOne(new LambdaQueryWrapperX<NestRecordDO>()
                .eq(NestRecordDO::getTaskId, taskId));
    }

    @Select("SELECT * FROM animal_nest_record WHERE task_id = #{taskId} LIMIT 1")
    NestRecordDO selectByTaskIdIncludingDeleted(@Param("taskId") Long taskId);

    @Update("UPDATE animal_nest_record SET deleted = 0, update_time = NOW() WHERE id = #{id}")
    void restoreDeletedById(@Param("id") Long id);

    default NestRecordDO selectByTaskCode(String taskCode) {
        return selectOne(new LambdaQueryWrapperX<NestRecordDO>()
                .eq(NestRecordDO::getTaskCode, taskCode));
    }

    default int deleteByNestId(Long nestId) {
        return delete(new LambdaQueryWrapperX<NestRecordDO>()
                .eq(NestRecordDO::getNestId, nestId));
    }

    default List<NestRecordDO> selectListByNestIdsAndYear(Collection<Long> nestIds, Integer monitorYear) {
        if (nestIds == null || nestIds.isEmpty()) {
            return new ArrayList<>();
        }
        return selectList(new LambdaQueryWrapperX<NestRecordDO>()
                .in(NestRecordDO::getNestId, nestIds)
                .eq(NestRecordDO::getMonitorYear, monitorYear));
    }

}
