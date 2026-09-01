package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 样方物种清单导出 Request VO")
@Data
public class PlantQuadratSpeciesExportReqVO {

    @Schema(description = "样方编号", example = "1024")
    private Long quadratId;

    @Schema(description = "类型：1-乔木，2-灌木，3-草本", example = "1")
    private Integer type;

    @Schema(description = "植物ID", example = "1")
    private Integer plantId;

    @Schema(description = "中文名", example = "红松")
    private String plantNameCn;

    @Schema(description = "拉丁名", example = "Pinus koraiensis")
    private String plantNameLat;
}
