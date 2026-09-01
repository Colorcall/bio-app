package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.validation.constraints.NotNull;

@Schema(description = "管理后台 - 真菌信息更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioFungiUpdateReqVO extends BioFungiBaseVO {

    @Schema(description = "真菌ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "真菌ID不能为空")
    private Long fungiId;

    public Long getFungiId() {
        return this.fungiId;
    }
}
