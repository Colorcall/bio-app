package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 动物信息 Excel 导出 VO，用于匹配用户模板
 */
@Data
public class BioAnimalsExportVO {

    @ExcelProperty(value = "门")
    @Schema(description = "门")
    private String phylumName;

    @ExcelProperty(value = "纲")  
    @Schema(description = "纲")
    private String className;

    @ExcelProperty(value = "目")
    @Schema(description = "目")
    private String orderName;

    @ExcelProperty(value = "科")
    @Schema(description = "科")
    private String familyName;

    @ExcelProperty(value = "属")
    @Schema(description = "属")
    private String genusName;

    @ExcelProperty(value = "种")
    @Schema(description = "种")
    private String chineseName;

    @ExcelProperty(value = "种拉丁名")
    @Schema(description = "种拉丁名")
    private String speciesNameLatin;

    @ExcelProperty(value = "形态特征")
    @Schema(description = "形态特征")
    private String morphology;

    @ExcelProperty(value = "生境特征")
    @Schema(description = "生境特征")
    private String habitat;

    @ExcelProperty(value = "分布")
    @Schema(description = "分布")
    private String distributionDescription;

    @ExcelProperty(value = "备注")
    @Schema(description = "备注")
    private String notes;

    @ExcelProperty(value = "保护等级(0=一级保护野生动物、国家一级保护野生植物,1=二级保护野生动物、国家二级保护野生植物,2=地方重点保护野生动物、非保护植物,3=三有保护动物,4=非保护动物,例如：1,2)")
    @Schema(description = "保护等级")
    private String protectionLevel;

    @ExcelProperty(value = "濒危等级(0=灭绝,1=野生灭绝,2=极危,3=濒危,4=易危,5=近危,6=无危,例如：1,2)")
    @Schema(description = "濒危等级")
    private String endangeredLevel;

}
