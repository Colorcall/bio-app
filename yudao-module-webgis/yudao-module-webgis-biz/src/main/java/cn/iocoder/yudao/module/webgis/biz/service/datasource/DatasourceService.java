package cn.iocoder.yudao.module.webgis.biz.service.datasource;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.datasource.vo.*;

import javax.validation.Valid;
import java.util.List;

/**
 * WebGIS 数据源 Service 接口
 *
 * @author Cascade
 */
public interface DatasourceService {

    /**
     * 创建数据源
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createDatasource(@Valid DatasourceCreateReqVO createReqVO);

    /**
     * 更新数据源
     *
     * @param updateReqVO 更新信息
     */
    void updateDatasource(@Valid DatasourceUpdateReqVO updateReqVO);

    /**
     * 删除数据源
     *
     * @param id 编号
     */
    void deleteDatasource(Long id);

    /**
     * 获得数据源
     *
     * @param id 编号
     * @return 数据源
     */
    DatasourceRespVO getDatasource(Long id);

    /**
     * 获得数据源分页
     *
     * @param pageReqVO 分页查询
     * @return 数据源分页
     */
    PageResult<DatasourceRespVO> getDatasourcePage(DatasourcePageReqVO pageReqVO);

    /**
     * 获取当前租户下的所有数据源列表
     * 
     * @return 数据源列表
     */
    List<DatasourceRespVO> getDatasourceList();
    
    /**
     * 测试数据源连接
     * 
     * @param id 数据源编号
     * @return 是否连接成功
     */
    boolean testConnection(Long id);
    
    /**
     * 获取数据源数量
     * 
     * @return 数据源数量
     */
    long getDatasourceCount();

    /**
     * 批量导入数据源
     *
     * @param importDatasources 导入数据源列表
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果
     */
    DatasourceImportRespVO importDatasourceList(List<DatasourceImportExcelVO> importDatasources, boolean isUpdateSupport);
}
