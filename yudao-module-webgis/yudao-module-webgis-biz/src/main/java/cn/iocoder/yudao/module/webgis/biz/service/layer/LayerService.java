package cn.iocoder.yudao.module.webgis.biz.service.layer;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerImportExcelVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerImportRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo.LayerUpdateReqVO;

import javax.validation.Valid;
import java.util.List;

/**
 * 图层 Service 接口
 *
 * @author Cascade
 */
public interface LayerService {

    /**
     * 创建图层
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createLayer(@Valid LayerCreateReqVO createReqVO);

    /**
     * 更新图层
     *
     * @param updateReqVO 更新信息
     */
    void updateLayer(@Valid LayerUpdateReqVO updateReqVO);

    /**
     * 删除图层
     *
     * @param id 编号
     */
    void deleteLayer(Long id);

    /**
     * 获得图层
     *
     * @param id 编号
     * @return 图层
     */
    LayerRespVO getLayer(Long id);

    /**
     * 获得图层分页
     *
     * @param pageReqVO 分页查询
     * @return 图层分页
     */
    PageResult<LayerRespVO> getLayerPage(LayerPageReqVO pageReqVO);

    /**
     * 获取指定租户下的所有图层
     * 
     * @return 图层列表
     */
    List<LayerRespVO> getLayerList();

    /**
     * 根据图层名称获取图层
     * 
     * @param name 图层名称
     * @return 图层
     */
    LayerRespVO getLayerByName(String name);

    /**
     * 根据 workspace + layerName 组合键精确查找图层。
     * 优先于 getLayerByName 使用，避免多 workspace 同名图层时查到错误结果。
     *
     * @param workspace GeoServer workspace，可为 null（降级为仅 layerName 查找）
     * @param layerName GeoServer 图层名（不含 workspace 前缀）
     * @return 图层，未找到时返回 null
     */
    LayerRespVO getLayerByWorkspaceAndLayerName(String workspace, String layerName);

    /**
     * 批量导入图层
     *
     * @param importLayers 导入图层列表
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果
     */
    LayerImportRespVO importLayerList(List<LayerImportExcelVO> importLayers, boolean isUpdateSupport);

    // ==================== Temporal Layer Support ====================

    /**
     * 获取支持时序的图层列表
     *
     * @return 时序图层列表
     */
    List<LayerRespVO> getTemporalLayers();

    /**
     * 获取图层的时间范围信息
     *
     * @param layerId 图层ID
     * @return 图层时间范围
     */
    LayerRespVO getLayerTemporalExtent(Long layerId);

    /**
     * 从GeoServer同步图层的时间维度信息
     *
     * @param layerId 图层ID
     */
    void syncTemporalInfoFromGeoServer(Long layerId);
}
