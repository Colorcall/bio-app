package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 草本层植物监测记录导出 VO
 */
@Data
public class PlantMonitorRecordHerbExportVO {

    // ========== 基础信息 ==========
    
    @ExcelProperty(value = "地点名称", index = 0)
    private String location;

    @ExcelProperty(value = "样地编号", index = 1)
    private String sampleCode;

    @ExcelProperty(value = "样方编号", index = 2)
    private String quadratCode;

    @ExcelProperty(value = "样方长×宽", index = 3)
    private String quadratSize;

    @ExcelProperty(value = "样地面积", index = 4)
    private String plotArea;

    @ExcelProperty(value = "经度", index = 5)
    private BigDecimal longitude;

    @ExcelProperty(value = "纬度", index = 6)
    private BigDecimal latitude;

    @ExcelProperty(value = "海拔", index = 7)
    private BigDecimal altitude;

    @ExcelProperty(value = "天气", index = 8)
    private String weather;

    @ExcelProperty(value = "调查日期", index = 9)
    @DateTimeFormat("yyyy-MM-dd")
    @ColumnWidth(20)
    private LocalDateTime surveyDate;

    @ExcelProperty(value = "调查人员", index = 10)
    private String surveyPersonnel;

    @ExcelProperty(value = "记录备注", index = 11)
    private String remark;

    // ========== 植物信息 ==========
    
    @ExcelProperty(value = "中文名", index = 12)
    private String plantChineseName;

    @ExcelProperty(value = "拉丁名", index = 13)
    private String plantLatinName;

    // ========== 草本层特有指标 ==========
    
    @ExcelProperty(value = "密度", index = 14)
    private Integer density;

    @ExcelProperty(value = "盖度", index = 15)
    private BigDecimal coverage;

    @ExcelProperty(value = "多度", index = 16)
    private Integer abundance;

    @ExcelProperty(value = "最大高度", index = 17)
    private BigDecimal maxHeight;

    @ExcelProperty(value = "平均高度", index = 18)
    private BigDecimal avgHeight;

    @ExcelProperty(value = "物候期", index = 19)
    private String phenology;

    @ExcelProperty(value = "物种备注", index = 20)
    private String speciesRemark;
}
