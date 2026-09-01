package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 真菌信息 Base VO，提供给添加、修改、详情的子 VO 使用
 */
@Data
public class BioFungiBaseVO {

    @Schema(description = "属ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "属ID不能为空")
    private Long genusId;

    @Schema(description = "中文名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "松茸")
    @NotEmpty(message = "中文名称不能为空")
    @ExcelProperty(value = "种")
    private String chineseName;

    @Schema(description = "物种拉丁名", requiredMode = Schema.RequiredMode.REQUIRED, example = "Tricholoma matsutake")
    @NotEmpty(message = "物种拉丁名不能为空")
    @ExcelProperty(value = "种拉丁名")
    private String speciesNameLatin;

    @Schema(description = "别名", example = "松口蘑")
    @ExcelProperty(value = "别名")
    private String alias;

    @Schema(description = "形态特征")
    @ExcelProperty(value = "形态特征")
    private String morphology;

    @Schema(description = "栖息地")
    @ExcelProperty(value = "生境特征")
    private String habitat;

    @Schema(description = "分布描述")
    @ExcelProperty(value = "分布")
    private String distributionDescription;

    @Schema(description = "用途")
    @ExcelProperty(value = "用途")
    private String usageInfo;

    @Schema(description = "保护级别")
    @ExcelProperty(value = "保护等级")
    private String protectionLevel;

    @Schema(description = "濒危等级")
    @ExcelProperty(value = "濒危等级")
    private String endangeredLevel;

    @Schema(description = "是否显示")
    private Boolean displayed;

    @Schema(description = "真菌图片URL（逗号分隔，支持多张）")
    private String fungiImageUrl;

    @Schema(description = "备注")
    @ExcelProperty(value = "备注")
    private String notes;

    @Schema(description = "记录时间")
    @ExcelProperty(value = "记录时间")
    private String recordTimeStr;

    // 手动添加 getter，避免某些场景下 Lombok 反射不生效
    public Long getGenusId() {
        return this.genusId;
    }
}
