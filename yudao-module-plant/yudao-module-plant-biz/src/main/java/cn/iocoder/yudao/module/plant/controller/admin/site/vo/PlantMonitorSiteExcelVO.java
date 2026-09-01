package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 植物监测点位 Excel VO
 */
@Data
public class PlantMonitorSiteExcelVO {

    @ExcelProperty("编号")
    private Long id;

    @ExcelProperty("名称")
    private String name;

    @ExcelProperty("编码")
    private String code;

    @ExcelProperty("监测类型")
    private String type;

    @ExcelProperty("地点名称")
    private String placeName;

    @ExcelProperty("样地编码")
    private String placeCode;

    @ExcelProperty("经度")
    private Double longitude;

    @ExcelProperty("纬度")
    private Double latitude;

    @ExcelProperty("海拔")
    private Double altitude;

    @ExcelProperty("描述")
    private String description;

    @ExcelProperty(value = "创建时间")
    private LocalDateTime createTime;

}
