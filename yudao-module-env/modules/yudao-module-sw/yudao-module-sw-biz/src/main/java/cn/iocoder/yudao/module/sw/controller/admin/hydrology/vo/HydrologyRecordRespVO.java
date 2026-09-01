package cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 水文监测记录 Response VO")
@ExcelIgnoreUnannotated
public class HydrologyRecordRespVO {

    @Schema(description = "主键", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @ExcelProperty("编号")
    private Long id;

    @Schema(description = "关联站点ID")
    private Long stationPkId;

    @Schema(description = "站点名称")
    @ExcelProperty("站点名称")
    private String stationName;

    @Schema(description = "日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("日期")
    @DateTimeFormat("yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDateTime recordDate;

    @Schema(description = "电池电压（V）")
    @ExcelProperty("电池电压(V)")
    private BigDecimal batteryVoltageV;

    @Schema(description = "累计流量（m³）")
    @ExcelProperty("累计流量(m³)")
    private BigDecimal cumulativeFlowM3;

    @Schema(description = "平均流速（m/s）")
    @ExcelProperty("平均流速(m/s)")
    private BigDecimal averageVelocityMs;

    @Schema(description = "平均流量（m³/s）")
    @ExcelProperty("平均流量(m³/s)")
    private BigDecimal averageFlowM3s;

    @Schema(description = "水深（m）")
    @ExcelProperty("水深(m)")
    private BigDecimal waterDepthM;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    public HydrologyRecordRespVO() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStationPkId() {
        return stationPkId;
    }

    public void setStationPkId(Long stationPkId) {
        this.stationPkId = stationPkId;
    }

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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
