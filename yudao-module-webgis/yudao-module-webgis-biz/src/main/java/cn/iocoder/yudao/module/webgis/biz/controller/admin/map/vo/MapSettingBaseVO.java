package cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 地图设置 Base VO，提供给添加、修改、查询等操作使用
 */
@Data
public class MapSettingBaseVO implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "地图名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "基础地图")
    @NotNull(message = "地图名称不能为空")
    @Size(max = 100, message = "地图名称长度不能超过100")
    @ExcelProperty("地图名称")
    private String name;

    @Schema(description = "初始中心点经度", requiredMode = Schema.RequiredMode.REQUIRED, example = "116.3")
    @NotNull(message = "初始中心点经度不能为空")
    @ExcelProperty("中心点经度")
    private Double centerLongitude;

    @Schema(description = "初始中心点纬度", requiredMode = Schema.RequiredMode.REQUIRED, example = "39.9")
    @NotNull(message = "初始中心点纬度不能为空")
    @ExcelProperty("中心点纬度")
    private Double centerLatitude;

    @Schema(description = "初始缩放级别", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @NotNull(message = "初始缩放级别不能为空")
    @ExcelProperty("缩放级别")
    private Integer zoomLevel;

    @Schema(description = "默认底图类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "streets")
    @NotNull(message = "默认底图类型不能为空")
    @Size(max = 50, message = "默认底图类型长度不能超过50")
    @ExcelProperty("底图类型")
    private String basemapType;
    
    @Schema(description = "地图引擎类型", example = "arcgis", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "地图引擎类型长度不能超过50")
    @ExcelProperty("地图引擎")
    private String engineType;
    
    @Schema(description = "是否启用", example = "true")
    @ExcelProperty("是否启用")
    private Boolean enabled;
    
    @Schema(description = "是否默认", example = "false", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @com.fasterxml.jackson.annotation.JsonProperty("defaultFlag")
    @ExcelProperty("是否默认")
    private Boolean defaultFlag;
    
    @Schema(description = "备注", example = "基础地图配置")
    @ExcelProperty("备注")
    private String remark;
}
