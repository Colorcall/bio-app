package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.validation.constraints.NotNull;

@Schema(description = "管理后台 - 动物信息更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioAnimalsUpdateReqVO extends BioAnimalsBaseVO {

    @Schema(description = "动物ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "动物ID不能为空")
    private Long animalId;
    
    // 手动添加 getter 方法
    public Long getAnimalId() {
        return animalId;
    }

}
