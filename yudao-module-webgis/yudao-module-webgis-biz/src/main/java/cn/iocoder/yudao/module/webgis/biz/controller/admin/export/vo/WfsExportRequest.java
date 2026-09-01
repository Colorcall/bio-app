package cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * WFS 导出请求 VO
 * 用于从 GeoServer WFS 服务查询并导出要素
 */
@Schema(description = "管理后台 - WebGIS WFS 导出请求")
@Data
public class WfsExportRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "数据源ID", required = true, example = "1")
    @NotBlank(message = "数据源ID不能为空")
    private Long datasourceId;

    @Schema(description = "图层类型名称 (workspace:layerName)", required = true, example = "xiaobeihu:Wetland_plots")
    @NotBlank(message = "图层类型名称不能为空")
    private String typeName;

    @Schema(description = "导出格式", required = true, example = "geojson")
    @NotBlank(message = "导出格式不能为空")
    private String format; // geojson, kml, csv

    @Schema(description = "导出文件名", example = "wetland_data")
    private String filename;

    @Schema(description = "CQL 过滤条件", example = "BBOX(the_geom, 113.0, 29.0, 114.0, 30.0)")
    private String cqlFilter;

    @Schema(description = "最大要素数量", example = "1000")
    private Integer maxFeatures;

    @Schema(description = "边界框 (minx,miny,maxx,maxy)", example = "113.0,29.0,114.0,30.0")
    private String bbox;

    @Schema(description = "坐标参考系统", example = "EPSG:4326")
    private String crs;

    @Schema(description = "是否包含属性", example = "true")
    private Boolean includeProperties;

    @Schema(description = "属性字段列表 (逗号分隔)", example = "name,type,area")
    private String propertyNames;
}
