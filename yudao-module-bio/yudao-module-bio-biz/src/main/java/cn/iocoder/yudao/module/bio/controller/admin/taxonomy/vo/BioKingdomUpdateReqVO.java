package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.validation.constraints.NotNull;

@Schema(description = "管理后台 - 生物界更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioKingdomUpdateReqVO extends BioKingdomBaseVO {

    @Schema(description = "界ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "界ID不能为空")
    private Long kingdomId; // 改回原来的字段名，保持一致性
    
    // 手动添加getter方法，避免Lombok生成的方法无法被识别
    public Long getKingdomId() {
        return kingdomId;
    }
}
