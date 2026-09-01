package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import javax.validation.Valid;
import java.util.List;

@Schema(description = "管理后台 - 植物监测记录创建 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@JsonIgnoreProperties(ignoreUnknown = true)
public class PlantMonitorRecordCreateReqVO extends PlantMonitorRecordBaseVO {
    @Schema(description = "监测数据（包含物种列表等）。注意：仅用于创建接口解析，不持久化。", required = false)
    @JsonProperty("monitorData")
    @Valid
    private PlantMonitorRecordMonitorDataVO monitorDataObj;

    @Schema(description = "物种数据列表（顶层字段，推荐使用）", required = false)
    @JsonProperty("speciesData")
    @Valid
    private List<PlantMonitorSpeciesItemVO> speciesData;
}
