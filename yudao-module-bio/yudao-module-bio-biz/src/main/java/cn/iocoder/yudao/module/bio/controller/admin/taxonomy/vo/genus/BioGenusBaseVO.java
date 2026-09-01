package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo.genus;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 生物属 Base VO，提供给添加、修改、列表、详情等接口的基础实体
 */
@Data
public class BioGenusBaseVO {

    @Schema(description = "生物属名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "猫属")
    @NotNull(message = "生物属名称不能为空")
    private String genusName;

    @Schema(description = "拉丁名", requiredMode = Schema.RequiredMode.REQUIRED, example = "Felis")
    private String latinName;

    @Schema(description = "所属科ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "所属科不能为空")
    private Long familyId;

    @Schema(description = "备注", example = "猫属包含家猫等猫科动物")
    private String remark;

}
