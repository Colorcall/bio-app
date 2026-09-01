package cn.iocoder.yudao.module.webgis.biz.service.export;

import cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo.ExportRequest;
import cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo.WfsExportRequest;

/**
 * WebGIS 数据导出服务接口
 */
public interface ExportService {

    /**
     * 导出为 GeoJSON 格式
     */
    byte[] exportToGeoJson(ExportRequest request);

    /**
     * 导出为 KML 格式
     */
    byte[] exportToKml(ExportRequest request);

    /**
     * 导出为 CSV 格式
     */
    byte[] exportToCsv(ExportRequest request);

    /**
     * 导出图层数据
     */
    byte[] exportLayerData(Long layerId, String format);

    /**
     * 从 GeoServer WFS 服务导出数据
     */
    byte[] exportFromWfs(WfsExportRequest request);
}
