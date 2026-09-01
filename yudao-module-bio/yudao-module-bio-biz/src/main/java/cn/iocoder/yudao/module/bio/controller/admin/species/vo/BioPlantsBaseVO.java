package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * 植物信息 Base VO，提供给添加、修改、详细的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class BioPlantsBaseVO {

    @Schema(description = "属ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "属ID不能为空")
    private Long genusId;

    @Schema(description = "中文名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "日本枫树")
    @NotEmpty(message = "中文名称不能为空")
    @ExcelProperty(value = "种")
    private String chineseName;

    @Schema(description = "物种拉丁名", requiredMode = Schema.RequiredMode.REQUIRED, example = "Acer palmatum")
    @NotEmpty(message = "物种拉丁名不能为空")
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

    @Schema(description = "保护级别", example = "国家二级保护植物")
    @ExcelProperty(value = "保护等级(0=一级保护野生动物、国家一级保护野生植物,1=二级保护野生动物、国家二级保护野生植物,2=地方重点保护野生动物、非保护植物,3=三有保护动物,4=非保护动物,例如：1,2)")
    private String protectionLevel;
    
    @Schema(description = "濒危等级", example = "易危（VU）")
    @ExcelProperty(value = "濒危等级(0=灭绝,1=野生灭绝,2=极危,3=濒危,4=易危,5=近危,6=无危,例如：1,2)")
    private String endangeredLevel;
    
    @Schema(description = "是否显示", example = "true")
    private Boolean displayed;
    
    @Schema(description = "创建者名称", example = "admin")
    private String creatorName;
    
    @Schema(description = "备注信息", example = "秋季变红，观赏价值高")
    private String remark;
    
    @Schema(description = "群落图片URL", example = "http://example.com/images/community.jpg")
    private String communityImageUrl;
    
    @Schema(description = "叶部图片URL", example = "http://example.com/images/leaf.jpg")
    private String leafImageUrl;
    
    @Schema(description = "根部图片URL", example = "http://example.com/images/root.jpg")
    private String rootImageUrl;
    
    @Schema(description = "茎部图片URL", example = "http://example.com/images/stem.jpg")
    private String stemImageUrl;
    
    @Schema(description = "花朵图片URL", example = "http://example.com/images/flower.jpg")
    private String flowerImageUrl;
    
    @Schema(description = "果实图片URL", example = "http://example.com/images/fruit.jpg")
    private String fruitImageUrl;
    
    @Schema(description = "全株图片URL", example = "http://example.com/images/whole.jpg")
    private String wholeImageUrl;

    @Schema(description = "备注", example = "这是一种非常珍贵的植物")
    @ExcelProperty(value = "备注")
    private String notes;

    @Schema(description = "记录时间")
    @ExcelProperty(value = "记录时间")
    private String recordTimeStr;
    
    // 手动添加getter方法，避免Lombok生成的方法无法被识别
    public Long getGenusId() {
        return this.genusId;
    }
}
