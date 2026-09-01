package cn.iocoder.yudao.module.webgis.biz.controller.admin.export.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 导出请求 VO
 */
@Schema(description = "管理后台 - WebGIS 导出请求")
@Data
public class ExportRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "导出文件名", example = "my_features")
    private String fileName;

    @Schema(description = "要导出的要素列表")
    private List<FeatureData> features;

    @Schema(description = "坐标参考系统", example = "EPSG:4326")
    private String crs;

    @Schema(description = "是否包含属性", example = "true")
    private Boolean includeProperties;

    @Data
    public static class FeatureData implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "要素ID")
        private String id;

        @Schema(description = "几何类型", example = "Point")
        private String geometryType;

        @Schema(description = "几何坐标")
        private Object coordinates;

        @Schema(description = "属性数据")
        private Map<String, Object> properties;
    }
}
