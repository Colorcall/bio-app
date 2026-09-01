package cn.iocoder.yudao.module.sw.controller.admin.hydrology.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.module.sw.framework.jackson.LocalDateTimeFlexDeserializer;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 水文监测记录更新 Request VO")
public class HydrologyRecordUpdateReqVO {

    @Schema(description = "主键", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "主键不能为空")
    private Long id;

    @Schema(description = "日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonDeserialize(using = LocalDateTimeFlexDeserializer.class)
    @NotNull(message = "日期不能为空")
    private LocalDateTime recordDate;

    @Schema(description = "关联站点ID")
    private Long stationPkId;

    @Schema(description = "站点名称")
    private String stationName;

    @Schema(description = "电池电压（V）")
    private BigDecimal batteryVoltageV;

    @Schema(description = "累计流量（m³）")
    private BigDecimal cumulativeFlowM3;

    @Schema(description = "平均流速（m/s）")
    private BigDecimal averageVelocityMs;

    @Schema(description = "平均流量（m³/s）")
    private BigDecimal averageFlowM3s;

    @Schema(description = "水深（m）")
    private BigDecimal waterDepthM;

    public HydrologyRecordUpdateReqVO() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDateTime recordDate) {
        this.recordDate = recordDate;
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
