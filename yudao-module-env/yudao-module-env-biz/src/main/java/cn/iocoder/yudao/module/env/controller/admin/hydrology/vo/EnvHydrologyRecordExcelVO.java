package cn.iocoder.yudao.module.env.controller.admin.hydrology.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnvHydrologyRecordExcelVO {

    @ExcelProperty(value = "ID", index = 0)
    private Long id;

    @ExcelProperty(value = "日期", index = 1)
    @DateTimeFormat("yyyy-MM-dd")
    @ColumnWidth(20)
    private LocalDateTime recordDate;

    @ExcelProperty(value = "电池电压(V)", index = 2)
    private BigDecimal batteryVoltageV;

    @ExcelProperty(value = "累计流量(m³)", index = 3)
    private BigDecimal cumulativeFlowM3;

    @ExcelProperty(value = "平均流速(m/s)", index = 4)
    private BigDecimal averageVelocityMs;

    @ExcelProperty(value = "平均流量(m³/s)", index = 5)
    private BigDecimal averageFlowM3s;

    @ExcelProperty(value = "水深(m)", index = 6)
    private BigDecimal waterDepthM;
}
