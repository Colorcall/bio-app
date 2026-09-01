package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 植物信息导出专用 VO - 只包含需要的15个字段
 */
@Schema(description = "管理后台 - 植物信息导出 VO")
@Data
public class BioPlantsExportVO {

    @Schema(description = "门名称", example = "被子植物门")
    @ExcelProperty(value = "门")
    private String phylumName;

    @Schema(description = "纲名称", example = "双子叶植物纲")
    @ExcelProperty(value = "纲")
    private String className;

    @Schema(description = "目名称", example = "无患子目")
    @ExcelProperty(value = "目")
    private String orderName;

    @Schema(description = "科名称", example = "槭树科")
    @ExcelProperty(value = "科")
    private String familyName;

    @Schema(description = "属名称", example = "槭树属")
    @ExcelProperty(value = "属")
    private String genusName;

    @Schema(description = "中文名称", example = "日本枫树")
    @ExcelProperty(value = "种")
    private String chineseName;

    @Schema(description = "物种拉丁名", example = "Acer palmatum")
    @ExcelProperty(value = "种拉丁名")
    private String speciesNameLatin;

    @Schema(description = "别名", example = "鸡爪槭")
    @ExcelProperty(value = "别名")
    private String alias;

    @Schema(description = "形态特征", example = "小乔木，可高达10米，树皮光滑...")
    @ExcelProperty(value = "形态特征")
    private String morphology;

    @Schema(description = "栖息地", example = "温带落叶阔叶林")
    @ExcelProperty(value = "生境特征")
    private String habitat;

    @Schema(description = "分布描述", example = "分布于中国东部及日本")
    @ExcelProperty(value = "分布")
    private String distributionDescription;

    @Schema(description = "用途", example = "观赏用，园林绿化")
    @ExcelProperty(value = "用途")
    private String usageInfo;

    @Schema(description = "备注", example = "这是一种非常珍贵的植物")
    @ExcelProperty(value = "备注")
    private String notes;

    @Schema(description = "保护级别", example = "国家二级保护植物")
    @ExcelProperty(value = "保护等级(0=一级保护野生动物、国家一级保护野生植物,1=二级保护野生动物、国家二级保护野生植物,2=地方重点保护野生动物、非保护植物,3=三有保护动物,4=非保护动物,例如：1,2)")
    private String protectionLevel;
    
    @Schema(description = "濒危等级", example = "易危（VU）")
    @ExcelProperty(value = "濒危等级(0=灭绝,1=野生灭绝,2=极危,3=濒危,4=易危,5=近危,6=无危,例如：1,2)")
    private String endangeredLevel;
}
