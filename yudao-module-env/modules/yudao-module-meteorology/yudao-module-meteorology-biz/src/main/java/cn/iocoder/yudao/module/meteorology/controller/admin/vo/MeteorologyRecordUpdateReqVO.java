package cn.iocoder.yudao.module.meteorology.controller.admin.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 气象监测记录更新 Request VO")
public class MeteorologyRecordUpdateReqVO {

    @Schema(description = "主键", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "主键不能为空")
    private Long id;

    @Schema(description = "关联站点ID")
    private Long stationPkId;

    @Schema(description = "站点标识（设备ID）")
    private String stationId;

    @Schema(description = "站点名称（抓吉/四合）")
    private String stationName;

    @Schema(description = "日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @NotNull(message = "日期不能为空")
    private LocalDateTime recordDate;

    @Schema(description = "电池电压（V）")
    private BigDecimal batteryVoltageV;

    @Schema(description = "风向（°）")
    private BigDecimal windDirectionDeg;

    @Schema(description = "大气压力（hpa）")
    private BigDecimal atmosphericPressureHpa;

    @Schema(description = "空气温度（℃）")
    private BigDecimal airTemperatureC;

    @Schema(description = "空气湿度（%）")
    private BigDecimal airHumidityPct;

    @Schema(description = "风速（m/s）")
    private BigDecimal windSpeedMs;

    @Schema(description = "雨量（mm）")
    private BigDecimal rainfallMm;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStationPkId() { return stationPkId; }
    public void setStationPkId(Long stationPkId) { this.stationPkId = stationPkId; }

    public String getStationId() {
        return stationId;
    }

    public void setStationId(String stationId) {
        this.stationId = stationId;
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

    public BigDecimal getWindDirectionDeg() {
        return windDirectionDeg;
    }

    public void setWindDirectionDeg(BigDecimal windDirectionDeg) {
        this.windDirectionDeg = windDirectionDeg;
    }

    public BigDecimal getAtmosphericPressureHpa() {
        return atmosphericPressureHpa;
    }

    public void setAtmosphericPressureHpa(BigDecimal atmosphericPressureHpa) {
        this.atmosphericPressureHpa = atmosphericPressureHpa;
    }

    public BigDecimal getAirTemperatureC() {
        return airTemperatureC;
    }

    public void setAirTemperatureC(BigDecimal airTemperatureC) {
        this.airTemperatureC = airTemperatureC;
    }

    public BigDecimal getAirHumidityPct() {
        return airHumidityPct;
    }

    public void setAirHumidityPct(BigDecimal airHumidityPct) {
        this.airHumidityPct = airHumidityPct;
    }

    public BigDecimal getWindSpeedMs() {
        return windSpeedMs;
    }

    public void setWindSpeedMs(BigDecimal windSpeedMs) {
        this.windSpeedMs = windSpeedMs;
    }

    public BigDecimal getRainfallMm() {
        return rainfallMm;
    }

    public void setRainfallMm(BigDecimal rainfallMm) {
        this.rainfallMm = rainfallMm;
    }
}
