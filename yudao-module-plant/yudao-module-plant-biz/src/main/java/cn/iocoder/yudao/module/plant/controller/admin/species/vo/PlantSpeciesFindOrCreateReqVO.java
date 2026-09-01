package cn.iocoder.yudao.module.plant.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;

@Schema(description = "管理后台 - 植物物种查找或创建 Request VO")
@Data
public class PlantSpeciesFindOrCreateReqVO {

    @Schema(description = "中文名", required = true, example = "红松")
    @NotEmpty(message = "中文名不能为空")
    private String chineseName;

    @Schema(description = "拉丁名", example = "Pinus koraiensis")
    private String latinName;
}
