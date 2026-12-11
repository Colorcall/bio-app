package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 植物样地导入 Excel VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantMonitorSiteImportExcelVO {

    @ExcelProperty("监测类型")
    private String type;

    @ExcelProperty("地点名称")
    private String placeName;

    @ExcelProperty("样地编号")
    private String placeCode;

    @ExcelProperty("样地名称")
    private String name;

    @ExcelProperty("样地面积")
    private String plotArea;

    @ExcelProperty("经度")
    private Double longitude;

    @ExcelProperty("纬度")
    private Double latitude;

    @ExcelProperty("海拔")
    private Double altitude;

    @ExcelProperty("描述")
    private String description;
}
