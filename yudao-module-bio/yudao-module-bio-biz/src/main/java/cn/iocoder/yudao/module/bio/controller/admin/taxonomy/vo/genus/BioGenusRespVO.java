package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 生物属 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioGenusRespVO extends BioGenusBaseVO {

    @Schema(description = "生物属编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long genusId;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "家族名称", example = "猫科")
    private String familyName;
    
    @Schema(description = "目名称", example = "食肉目")
    private String orderName;
    
    @Schema(description = "纲名称", example = "哺乳纲")
    private String className;
    
    @Schema(description = "门名称", example = "脊索动物门")
    private String phylumName;
    
    @Schema(description = "界名称", example = "动物界")
    private String kingdomName;

}
