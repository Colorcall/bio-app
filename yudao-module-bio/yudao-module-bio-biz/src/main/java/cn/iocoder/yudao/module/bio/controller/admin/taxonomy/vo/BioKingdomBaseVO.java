package cn.iocoder.yudao.module.bio.controller.admin.taxonomy.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 生物界 Base VO，提供给添加、修改、详情的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class BioKingdomBaseVO {

    @Schema(description = "拉丁名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "Animalia")
    @NotNull(message = "拉丁名称不能为空")
    private String kingdomNameLatin;

    @Schema(description = "中文名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "动物界")
    @NotNull(message = "中文名称不能为空")
    private String kingdomNameChinese;

}
