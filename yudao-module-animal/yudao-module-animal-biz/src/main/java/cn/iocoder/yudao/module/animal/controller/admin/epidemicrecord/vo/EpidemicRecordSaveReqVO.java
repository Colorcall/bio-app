package cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import javax.validation.constraints.*;
import java.math.BigDecimal;

@Schema
@Data
public class EpidemicRecordSaveReqVO {

    @Schema
    private Long id;

    @Schema(description = "监测站ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "未找到对应的监测站，请检查监测站名称是否正确")
    private Long stationId;

    @Schema(description = "监测时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "监测时间不能为空")
    private LocalDateTime monitorDate;

    @Schema
    private String speciesName;

    @Schema
    private Integer populationCount;

    @Schema
    private BigDecimal longitude;

    @Schema
    private BigDecimal latitude;

    @Schema
    private String ecoFeatures;

    @Schema
    private String monitorUser;

    @Schema
    private String patrolRoute;

    @Schema
    private String notes;

    @Schema
    private List<String> attachmentUrls;

}
