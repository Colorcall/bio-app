package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.validation.constraints.NotNull;

@Schema(description = "管理后台 - 植物信息更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioPlantsUpdateReqVO extends BioPlantsBaseVO {

    @Schema(description = "植物ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "植物ID不能为空")
    private Integer plantId;
    
    // 手动添加getter方法，避免Lombok生成的方法无法被识别
    public Integer getPlantId() {
        return this.plantId;
    }
}
