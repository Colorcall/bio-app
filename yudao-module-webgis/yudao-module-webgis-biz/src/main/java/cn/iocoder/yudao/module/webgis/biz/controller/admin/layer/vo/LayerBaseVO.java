package cn.iocoder.yudao.module.webgis.biz.controller.admin.layer.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 图层管理 Base VO，提供给添加、修改、查询等操作使用
 * 
 * @author Cascade
 */
@Data
public class LayerBaseVO implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "图层名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "基础底图")
    @NotEmpty(message = "图层名称不能为空")
    @Size(max = 100, message = "图层名称长度不能超过100")
    @ExcelProperty("图层名称")
    private String name;

    @Schema(description = "图层类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "feature")
    @NotEmpty(message = "图层类型不能为空")
    @Size(max = 50, message = "图层类型长度不能超过50")
    @ExcelProperty("图层类型")
    private String type;

    @Schema(description = "提供方类型（arcgis、geoserver 等）", example = "arcgis")
    @Size(max = 50, message = "提供方类型长度不能超过50")
    @Pattern(regexp = "^(arcgis|geoserver|mapbox|leaflet)$", 
             message = "提供方类型必须是: arcgis, geoserver, mapbox, leaflet 之一")
    @ExcelProperty("提供方")
    private String providerType;

    @Schema(description = "服务类型（wms、wfs、wmts 等）", example = "wms")
    @Size(max = 50, message = "服务类型长度不能超过50")
    @Pattern(regexp = "^(wms|wfs|wmts|rest|tile|vector|geojson|csv|kml)$", 
             message = "服务类型必须是: wms, wfs, wmts, rest, tile, vector, geojson, csv, kml 之一")
    @ExcelProperty("服务类型")
    private String serviceType;

    @Schema(description = "GeoServer 工作空间", example = "biodiversity")
    @Size(max = 100, message = "工作空间长度不能超过100")
    @Pattern(regexp = "^[a-zA-Z0-9_-]*$", 
             message = "工作空间只能包含字母、数字、下划线和连字符")
    @ExcelProperty("工作空间")
    private String workspace;

    @Schema(description = "GeoServer 图层名称", example = "biodiversity:species_points")
    @Size(max = 200, message = "图层名称长度不能超过200")
    @ExcelProperty("GeoServer图层名")
    private String layerName;

    @Schema(description = "图层URL地址", example = "https://services.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer")
    @ExcelProperty("图层URL")
    private String url;

    @Schema(description = "显示顺序", example = "1")
    @Min(value = 0, message = "显示顺序不能小于0")
    @ExcelProperty("显示顺序")
    private Integer order;

    @Schema(description = "是否可见", example = "true")
    @NotNull(message = "是否可见不能为空")
    @ExcelProperty("是否可见")
    private Boolean visible;

    @Schema(description = "图层配置，JSON格式", example = "{\"opacity\": 0.8, \"popupEnabled\": true}")
    @ExcelProperty("图层配置")
    private String config;

    @Schema(description = "关联的数据源ID", example = "1")
    @ExcelProperty("数据源ID")
    private Long datasourceId;
    
    // ==================== Temporal Layer Support ====================
    
    @Schema(description = "是否支持时序查询", example = "false")
    private Boolean timeEnabled;
    
    @Schema(description = "时间维度名称", example = "time")
    private String timeDimensionName;
    
    @Schema(description = "时间范围开始", example = "2020-01-01T00:00:00")
    private java.time.LocalDateTime timeStart;
    
    @Schema(description = "时间范围结束", example = "2024-12-31T23:59:59")
    private java.time.LocalDateTime timeEnd;
    
    @Schema(description = "默认时间", example = "2024-01-01T00:00:00")
    private java.time.LocalDateTime timeDefault;
    
    @Schema(description = "时间分辨率", example = "day")
    private String timeResolution;
    
    @Schema(description = "预定义时间步长(JSON数组)", example = "[\"2024-01-01T00:00:00Z\",\"2024-02-01T00:00:00Z\"]")
    private String timeSteps;
    
    @Schema(description = "时间单位格式", example = "ISO8601")
    private String timeUnits;
}
