package cn.iocoder.yudao.module.animal.dal.mysql.epidemicstation;

import java.util.*;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.module.animal.dal.dataobject.epidemicstation.EpidemicStationDO;
import org.apache.ibatis.annotations.Mapper;
import cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo.*;

/**
 * 疫源疫病监测站信息 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface EpidemicStationMapper extends BaseMapperX<EpidemicStationDO> {

    default PageResult<EpidemicStationDO> selectPage(EpidemicStationPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<EpidemicStationDO>()
                .eqIfPresent(EpidemicStationDO::getDeptId, reqVO.getDeptId())
                .likeIfPresent(EpidemicStationDO::getStationName, reqVO.getStationName())
                .eqIfPresent(EpidemicStationDO::getStationLevel, reqVO.getStationLevel())
                .eqIfPresent(EpidemicStationDO::getPrincipal, reqVO.getPrincipal())
                .eqIfPresent(EpidemicStationDO::getContactPhone, reqVO.getContactPhone())
                .eqIfPresent(EpidemicStationDO::getNotes, reqVO.getNotes())
                .eqIfPresent(EpidemicStationDO::getAttachmentUrls, reqVO.getAttachmentUrls())
                .betweenIfPresent(EpidemicStationDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(EpidemicStationDO::getId));
    }

}