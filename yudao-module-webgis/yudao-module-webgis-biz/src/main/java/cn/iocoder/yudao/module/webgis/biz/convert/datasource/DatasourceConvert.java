package cn.iocoder.yudao.module.webgis.biz.convert.datasource;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.DatasourceUpdateReqVO;
import cn.iocoder.yudao.module.webgis.biz.dal.dataobject.datasource.DatasourceDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * WebGIS 数据源 Convert
 *
 * @author Cascade
 */
@Mapper
public interface DatasourceConvert {

    DatasourceConvert INSTANCE = Mappers.getMapper(DatasourceConvert.class);

    DatasourceDO convert(DatasourceCreateReqVO bean);

    DatasourceDO convert(DatasourceUpdateReqVO bean);

    DatasourceRespVO convert(DatasourceDO bean);

    List<DatasourceRespVO> convertList(List<DatasourceDO> list);

    PageResult<DatasourceRespVO> convertPage(PageResult<DatasourceDO> page);

}
