package cn.iocoder.yudao.module.env.controller.admin.hydrology.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnvHydrologyRecordRespVO {

    @Schema(description = "ID")
    private Long id;

    @Schema(description = "站点主键ID")
    private Long stationPkId;

    @Schema(description = "站点名称")
    private String stationName;

    @Schema(description = "日期")
    private LocalDateTime recordDate;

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
}
