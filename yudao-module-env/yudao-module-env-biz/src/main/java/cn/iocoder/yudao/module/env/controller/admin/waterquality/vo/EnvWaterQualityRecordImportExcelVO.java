package cn.iocoder.yudao.module.env.controller.admin.waterquality.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 环境-水质监测记录 Excel 导入 VO
 * 字段与顺序保持与原生态模块一致
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EnvWaterQualityRecordImportExcelVO {

    @ExcelProperty(value = "站点名称", index = 0)
    @ColumnWidth(16)
    private String stationName;

    @ExcelProperty(value = "日期", index = 1)
    @ColumnWidth(20)
    @DateTimeFormat("yyyy-MM-dd")
    private LocalDateTime recordDate;

    @ExcelProperty(value = "电池电压(V)", index = 2)
    private BigDecimal batteryVoltageV;

    @ExcelProperty(value = "总溶解固体(g/L)", index = 3)
    private BigDecimal totalDissolvedSolidsGL;

    @ExcelProperty(value = "COD(mg/L)", index = 4)
    private BigDecimal codMgL;

    @ExcelProperty(value = "水温(℃)", index = 5)
    private BigDecimal waterTemperatureC;

    @ExcelProperty(value = "溶解氧(mg/L)", index = 6)
    private BigDecimal dissolvedOxygenMgL;

    @ExcelProperty(value = "浊度(NTU)", index = 7)
    private BigDecimal turbidityNtu;

    @ExcelProperty(value = "电导率(mS/cm)", index = 8)
    private BigDecimal conductivityMsCm;

    @ExcelProperty(value = "叶绿素(μg/L)", index = 9)
    private BigDecimal chlorophyllUgL;

    @ExcelProperty(value = "蓝绿藻(μg/L)", index = 10)
    private BigDecimal cyanobacteriaUgL;

    @ExcelProperty(value = "pH", index = 11)
    private BigDecimal ph;

    @ExcelProperty(value = "铵离子(mg/L)", index = 12)
    private BigDecimal ammoniumIonMgL;

    @ExcelProperty(value = "氨氮(mg/L)", index = 13)
    private BigDecimal ammoniaNitrogenMgL;

    @ExcelProperty(value = "盐度(ppt)", index = 14)
    private BigDecimal salinityPpt;

    @ExcelProperty(value = "悬浮物(mg/L)", index = 15)
    private BigDecimal suspendedSolidsMgL;

    @ExcelProperty(value = "透明度(cm)", index = 16)
    private BigDecimal transparencyCm;
}
