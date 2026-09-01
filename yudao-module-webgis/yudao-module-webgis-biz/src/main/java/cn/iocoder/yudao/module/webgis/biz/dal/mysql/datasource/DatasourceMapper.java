package cn.iocoder.yudao.module.webgis.biz.dal.mysql.datasource;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourcePageReqVO;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.datasource.DatasourceDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * WebGIS 数据源 Mapper
 *
 * @author Cascade
 */
@Mapper
public interface DatasourceMapper extends BaseMapperX<DatasourceDO> {

    default PageResult<DatasourceDO> selectPage(DatasourcePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<DatasourceDO>()
                .likeIfPresent(DatasourceDO::getName, reqVO.getName())
                .eqIfPresent(DatasourceDO::getType, reqVO.getType())
                .eqIfPresent(DatasourceDO::getEnabled, reqVO.getEnabled())
                .betweenIfPresent(DatasourceDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(DatasourceDO::getId));
    }

}
