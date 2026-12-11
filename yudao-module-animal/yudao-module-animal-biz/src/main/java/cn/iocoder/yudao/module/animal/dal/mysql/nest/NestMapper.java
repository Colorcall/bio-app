package cn.iocoder.yudao.module.animal.dal.mysql.nest;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.nest.NestDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import cn.iocoder.yudao.module.animal.controller.admin.nest.vo.*;

/**
 * 鸟巢档案 Mapper
 *
 * @author Antigravity
 */
@Mapper
public interface NestMapper extends BaseMapperX<NestDO> {

    default PageResult<NestDO> selectPage(NestPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<NestDO>()
                .likeIfPresent(NestDO::getNestCode, reqVO.getNestCode())
                .likeIfPresent(NestDO::getLocation, reqVO.getLocation())
                .eqIfPresent(NestDO::getNestType, reqVO.getNestType())
                .eqIfPresent(NestDO::getStatus, reqVO.getStatus())
                .orderByDesc(NestDO::getId));
    }

    default NestDO selectByCodeAndLocation(String nestCode, String location) {
        return selectOne(new LambdaQueryWrapperX<NestDO>()
                .eq(NestDO::getNestCode, nestCode)
                .eq(NestDO::getLocation, location));
    }

    @Select("SELECT * FROM animal_nest WHERE nest_code = #{nestCode} AND location = #{location} LIMIT 1")
    NestDO selectByCodeAndLocationIncludingDeleted(@Param("nestCode") String nestCode, @Param("location") String location);

    @Update("UPDATE animal_nest SET deleted = 0, update_time = NOW() WHERE id = #{id}")
    void restoreDeletedById(@Param("id") Long id);

    default List<NestDO> selectListByLocation(String location) {
        return selectList(new LambdaQueryWrapperX<NestDO>()
                .eq(NestDO::getLocation, location));
    }

}
