package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.validation.constraints.NotNull;

@Schema(description = "管理后台 - 生物属更新 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioGenusUpdateReqVO extends BioGenusBaseVO {

    @Schema(description = "生物属编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "生物属编号不能为空")
    private Long genusId;
    
    // 手动添加 getter 方法
    public Long getGenusId() {
        return genusId;
    }
}
