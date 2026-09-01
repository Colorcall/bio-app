package cn.iocoder.yudao.module.webgis.biz.controller.admin.proxy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 空间查询请求 VO
 */
@Data
@Schema(description = "空间查询请求")
public class SpatialQueryReqVO {

    @Schema(description = "数据源ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "数据源ID不能为空")
    private Long datasourceId;

    @Schema(description = "图层名称 (workspace:layerName 格式)", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "图层名称不能为空")
    private String typeName;

    @Schema(description = "空间操作类型: INTERSECTS, WITHIN, CONTAINS, DWITHIN (buffer)", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "空间操作类型不能为空")
    private String spatialOperator;

    @Schema(description = "查询几何体 (GeoJSON 或 WKT 格式)")
    private String geometry;

    @Schema(description = "几何格式: geojson 或 wkt", example = "geojson")
    private String geometryFormat = "geojson";

    @Schema(description = "缓冲距离 (仅用于 DWITHIN 操作，单位米)")
    private Double bufferDistance;

    @Schema(description = "额外的 CQL 过滤条件")
    private String cqlFilter;

    @Schema(description = "最大返回要素数量", example = "1000")
    private Integer maxFeatures = 1000;

    @Schema(description = "返回的属性字段列表 (逗号分隔，为空则返回全部)")
    private String propertyNames;

    @Schema(description = "排序字段")
    private String sortBy;

    @Schema(description = "排序方向: ASC, DESC")
    private String sortOrder;

    @Schema(description = "几何列名称 (默认为 the_geom，常见值: geom, shape, geometry)", example = "the_geom")
    private String geometryColumn;
}
