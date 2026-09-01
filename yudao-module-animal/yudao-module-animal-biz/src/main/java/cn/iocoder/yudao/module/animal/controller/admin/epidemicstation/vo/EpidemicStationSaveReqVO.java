package cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import javax.validation.constraints.*;

@Schema
@Data
public class EpidemicStationSaveReqVO {

    @Schema
    private Long id;

    @Schema
    private Long deptId;

    @Schema(description = "监测站名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "监测站名称不能为空")
    private String stationName;

    @Schema
    private String stationLevel;

    @Schema
    private String principal;

    @Schema
    private String contactPhone;

    @Schema
    private String notes;

    @Schema
    private List<String> attachmentUrls;

}
