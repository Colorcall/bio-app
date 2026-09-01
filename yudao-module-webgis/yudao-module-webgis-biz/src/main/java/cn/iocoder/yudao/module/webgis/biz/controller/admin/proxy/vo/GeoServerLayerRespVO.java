package cn.iocoder.yudao.module.webgis.biz.controller.admin.proxy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * GeoServer 图层响应 VO
 */
@Data
public class GeoServerLayerRespVO {

    @Schema(description = "图层名称，例如 workspace:layerName")
    private String name;

    @Schema(description = "工作空间名称，例如 workspace")
    private String workspace;

    @Schema(description = "图层标题，便于展示")
    private String title;

    @Schema(description = "服务类型，wms 或 wfs")
    private String serviceType;
}
