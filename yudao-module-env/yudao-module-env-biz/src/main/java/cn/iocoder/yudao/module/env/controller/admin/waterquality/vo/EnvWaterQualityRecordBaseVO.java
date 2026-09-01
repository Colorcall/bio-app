package cn.iocoder.yudao.module.env.controller.admin.waterquality.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class EnvWaterQualityRecordBaseVO {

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

    @Schema(description = "总溶解固体（g/L）")
    private BigDecimal totalDissolvedSolidsGL;

    @Schema(description = "COD(mg/L)")
    private BigDecimal codMgL;

    @Schema(description = "水温（℃）")
    private BigDecimal waterTemperatureC;

    @Schema(description = "溶解氧（mg/L）")
    private BigDecimal dissolvedOxygenMgL;

    @Schema(description = "浊度(NTU)")
    private BigDecimal turbidityNtu;

    @Schema(description = "电导率(mS/cm)")
    private BigDecimal conductivityMsCm;

    @Schema(description = "叶绿素（μg/L）")
    private BigDecimal chlorophyllUgL;

    @Schema(description = "蓝绿藻（μg/L）")
    private BigDecimal cyanobacteriaUgL;

    @Schema(description = "PH(°)")
    private BigDecimal ph;

    @Schema(description = "铵离子（mg/L）")
    private BigDecimal ammoniumIonMgL;

    @Schema(description = "氨氮(mg/L)")
    private BigDecimal ammoniaNitrogenMgL;

    @Schema(description = "盐度(ppt)")
    private BigDecimal salinityPpt;

    @Schema(description = "悬浮物（mg/L）")
    private BigDecimal suspendedSolidsMgL;

    @Schema(description = "透明度（cm）")
    private BigDecimal transparencyCm;
}
