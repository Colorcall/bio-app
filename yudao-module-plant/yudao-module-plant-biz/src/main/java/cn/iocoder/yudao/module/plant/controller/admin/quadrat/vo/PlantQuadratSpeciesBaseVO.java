package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class PlantQuadratSpeciesBaseVO {

    @Schema(description = "样方编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "样方编号不能为空")
    private Long quadratId;

    @Schema(description = "类型：1-乔木，2-灌木，3-草本", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "类型不能为空")
    private Integer type;

    @Schema(description = "植物ID", example = "1")
    private Integer plantId;

    @Schema(description = "中文名", example = "红松")
    private String plantNameCn;

    @Schema(description = "拉丁名", example = "Pinus koraiensis")
    private String plantNameLat;

    @Schema(description = "备注", example = "基线名录")
    private String remark;

    public Long getQuadratId() {
        return quadratId;
    }

    public Integer getType() {
        return type;
    }

    public Integer getPlantId() {
        return plantId;
    }

    public String getPlantNameCn() {
        return plantNameCn;
    }

    public String getPlantNameLat() {
        return plantNameLat;
    }

    public String getRemark() {
        return remark;
    }
}
