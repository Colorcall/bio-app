package cn.iocoder.yudao.module.env.controller.admin.meteorology.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnvMeteorologyRecordRespVO {

    @Schema(description = "ID")
    private Long id;

    @Schema(description = "关联站点主键ID")
    private Long stationPkId;

    @Schema(description = "站点标识（设备ID）")
    private String stationId;

    @Schema(description = "站点名称")
    private String stationName;

    @Schema(description = "日期")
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
}
