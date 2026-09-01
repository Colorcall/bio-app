package cn.iocoder.yudao.module.env.controller.admin.hydrology.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnvHydrologyRecordBaseVO {

    private Long stationPkId;

    @Schema(description = "站点名称")
    private String stationName;

    @Schema(description = "日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "日期不能为空")
    @PastOrPresent(message = "日期不能是未来时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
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
