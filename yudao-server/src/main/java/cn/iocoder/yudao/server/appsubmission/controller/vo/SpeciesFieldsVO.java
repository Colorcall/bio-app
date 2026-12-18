package cn.iocoder.yudao.server.appsubmission.controller.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** Only these text fields are editable by a reviewer. Keys and photos are server-controlled. */
@Data
public class SpeciesFieldsVO {
    @Schema(description = "中文名称")
    @NotBlank(message = "请填写中文名称")
    @Size(max = 100, message = "中文名称不能超过 100 字")
    private String chineseName;

    @Schema(description = "拉丁学名")
    @NotBlank(message = "请填写拉丁学名")
    @Size(max = 100, message = "拉丁学名不能超过 100 字")
    private String speciesNameLatin;

    @Schema(description = "别名")
    @Size(max = 255, message = "别名不能超过 255 字")
    private String alias;

    @Schema(description = "保护级别")
    @Size(max = 50)
    private String protectionLevel;

    @Schema(description = "濒危等级")
    @Size(max = 50)
    private String endangeredLevel;

    @Schema(description = "形态特征")
    @Size(max = 4000, message = "形态特征不能超过 4000 字")
    private String morphology;

    @Schema(description = "生境特征")
    @Size(max = 4000, message = "生境特征不能超过 4000 字")
    private String habitat;

    @Schema(description = "分布")
    @Size(max = 4000, message = "分布不能超过 4000 字")
    private String distributionDescription;

    @Schema(description = "用途")
    @Size(max = 4000, message = "用途不能超过 4000 字")
    private String usageInfo;

    @Schema(description = "备注信息")
    @Size(max = 500, message = "备注信息不能超过 500 字")
    private String remark;

    @Schema(description = "补充说明")
    @Size(max = 4000, message = "补充说明不能超过 4000 字")
    private String notes;
}
