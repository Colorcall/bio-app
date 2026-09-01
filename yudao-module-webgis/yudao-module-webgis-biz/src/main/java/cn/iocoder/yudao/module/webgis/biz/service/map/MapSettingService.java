package cn.iocoder.yudao.module.webgis.biz.service.map;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingCreateReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingImportExcelVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingImportRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingPageReqVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingRespVO;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo.MapSettingUpdateReqVO;

import javax.validation.Valid;
import java.util.List;

/**
 * 地图设置 Service 接口
 *
 * @author Cascade
 */
public interface MapSettingService {

    /**
     * 创建地图设置
     *
     * @param createReqVO 创建信息
     * @return 编号
     */
    Long createMapSetting(@Valid MapSettingCreateReqVO createReqVO);

    /**
     * 更新地图设置
     *
     * @param updateReqVO 更新信息
     */
    void updateMapSetting(@Valid MapSettingUpdateReqVO updateReqVO);

    /**
     * 删除地图设置
     *
     * @param id 编号
     */
    void deleteMapSetting(Long id);

    /**
     * 获得地图设置
     *
     * @param id 编号
     * @return 地图设置
     */
    MapSettingRespVO getMapSetting(Long id);

    /**
     * 获得地图设置分页
     *
     * @param pageReqVO 分页查询
     * @return 地图设置分页
     */
    PageResult<MapSettingRespVO> getMapSettingPage(MapSettingPageReqVO pageReqVO);

    /**
     * 获取默认地图设置
     *
     * @return 默认地图设置，如果不存在则返回 null
     */
    MapSettingRespVO getDefaultMapSetting();

    /**
     * 批量导入地图设置
     *
     * @param importMapSettings 导入地图设置列表
     * @param isUpdateSupport 是否支持更新
     * @return 导入结果
     */
    MapSettingImportRespVO importMapSettingList(List<MapSettingImportExcelVO> importMapSettings, boolean isUpdateSupport);

}
