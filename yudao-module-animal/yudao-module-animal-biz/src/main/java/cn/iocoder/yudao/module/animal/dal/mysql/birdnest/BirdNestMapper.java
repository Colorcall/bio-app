package cn.iocoder.yudao.module.animal.dal.mysql.birdnest;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.birdnest.BirdNestDO;
import org.apache.ibatis.annotations.Mapper;
import cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo.*;

/**
 * 鸟巢监测统计 Mapper
 *
 * @author Antigravity
 */
@Mapper
public interface BirdNestMapper extends BaseMapperX<BirdNestDO> {

    default PageResult<BirdNestDO> selectPage(BirdNestPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<BirdNestDO>()
                .likeIfPresent(BirdNestDO::getLocation, reqVO.getLocation())
                .eqIfPresent(BirdNestDO::getMonitorYear, reqVO.getMonitorYear())
                .orderByDesc(BirdNestDO::getId));
    }

    default BirdNestDO selectByLocationAndYear(String location, Integer monitorYear) {
        return selectOne(new LambdaQueryWrapperX<BirdNestDO>()
                .eq(BirdNestDO::getLocation, location)
                .eq(BirdNestDO::getMonitorYear, monitorYear));
    }

}
