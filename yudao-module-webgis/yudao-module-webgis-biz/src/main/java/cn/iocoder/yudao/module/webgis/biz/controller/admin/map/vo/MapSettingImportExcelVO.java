package cn.iocoder.yudao.module.webgis.biz.controller.admin.map.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 地图设置 Excel 导入 VO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MapSettingImportExcelVO {

    @ExcelProperty("地图名称")
    private String name;

    @ExcelProperty("中心点经度")
    private Double centerLongitude;

    @ExcelProperty("中心点纬度")
    private Double centerLatitude;

    @ExcelProperty("缩放级别")
    private Integer zoomLevel;

    @ExcelProperty("底图类型")
    private String basemapType;

    @ExcelProperty("地图引擎")
    private String engineType;

    @ExcelProperty("是否启用")
    private String enabled;

    @ExcelProperty("是否默认")
    private String defaultFlag;

    @ExcelProperty("备注")
    private String remark;
}
