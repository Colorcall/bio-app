package cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.alibaba.excel.annotation.format.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 水文监测记录 Excel 导入 VO
 */
public class HydrologyRecordImportExcelVO {

    @ExcelProperty(value = "站点名称", index = 0)
    @ColumnWidth(16)
    private String stationName;

    @ExcelProperty(value = "日期", index = 1)
    @ColumnWidth(20)
    @DateTimeFormat("yyyy-MM-dd")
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

    public HydrologyRecordImportExcelVO() {}

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public LocalDateTime getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDateTime recordDate) {
        this.recordDate = recordDate;
    }

    public BigDecimal getBatteryVoltageV() {
        return batteryVoltageV;
    }

    public void setBatteryVoltageV(BigDecimal batteryVoltageV) {
        this.batteryVoltageV = batteryVoltageV;
    }

    public BigDecimal getCumulativeFlowM3() {
        return cumulativeFlowM3;
    }

    public void setCumulativeFlowM3(BigDecimal cumulativeFlowM3) {
        this.cumulativeFlowM3 = cumulativeFlowM3;
    }

    public BigDecimal getAverageVelocityMs() {
        return averageVelocityMs;
    }

    public void setAverageVelocityMs(BigDecimal averageVelocityMs) {
        this.averageVelocityMs = averageVelocityMs;
    }

    public BigDecimal getAverageFlowM3s() {
        return averageFlowM3s;
    }

    public void setAverageFlowM3s(BigDecimal averageFlowM3s) {
        this.averageFlowM3s = averageFlowM3s;
    }

    public BigDecimal getWaterDepthM() {
        return waterDepthM;
    }

    public void setWaterDepthM(BigDecimal waterDepthM) {
        this.waterDepthM = waterDepthM;
    }
}
