package cn.iocoder.yudao.module.plant.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 植物物种 Response VO")
@Data
public class PlantSpeciesRespVO {

    @Schema(description = "物种ID", required = true, example = "1")
    private Long id;

    @Schema(description = "物种ID", required = true, example = "1")
    private Long plantId;

    @Schema(description = "中文名", required = true, example = "红松")
    private String chineseName;

    @Schema(description = "拉丁名", required = true, example = "Pinus koraiensis")
    private String latinName;

    @Schema(description = "别名", example = "朝鲜松")
    private String alias;

    @Schema(description = "属名", example = "松属")
    private String genus;

    @Schema(description = "科名", example = "松科")
    private String family;

    @Schema(description = "目名", example = "松柏目")
    private String order;

    @Schema(description = "纲名", example = "松柏纲")
    private String clazz;

    @Schema(description = "门名", example = "裸子植物门")
    private String phylum;

    @Schema(description = "界名", example = "植物界")
    private String kingdom;

    @Schema(description = "显示名称", example = "红松 (Pinus koraiensis)")
    private String displayName;
}
