package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 植物名录 Excel 导入 VO
 */
@Data
public class BioPlantsImportVO {

    @Schema(description = "门", example = "被子植物门")
    @ExcelProperty(value = "门")
    private String phylum;

    @Schema(description = "纲", example = "双子叶植物纲")
    @ExcelProperty(value = "纲")
    private String className;

    @Schema(description = "目", example = "杨柳目")
    @ExcelProperty(value = "目")
    private String orderName;

    @Schema(description = "科", example = "杨柳科")
    @ExcelProperty(value = "科")
    private String familyName;

    @Schema(description = "属", example = "杨属")
    @ExcelProperty(value = "属")
    private String genusName;

    @Schema(description = "种", requiredMode = Schema.RequiredMode.REQUIRED, example = "山杨")
    @ExcelProperty(value = "种")
    private String chineseName;

    @Schema(description = "种拉丁名", requiredMode = Schema.RequiredMode.REQUIRED, example = "Populus davidiana")
    @ExcelProperty(value = "种拉丁名")
    private String speciesNameLatin;

    @Schema(description = "别名", example = "白杨树")
    @ExcelProperty(value = "别名")
    private String alias;

    @Schema(description = "形态特征")
    @ExcelProperty(value = "形态特征")
    private String morphology;

    @Schema(description = "生境特征")
    @ExcelProperty(value = "生境特征")
    private String habitat;

    @Schema(description = "分布")
    @ExcelProperty(value = "分布")
    private String distributionDescription;
    
    @Schema(description = "用途")
    @ExcelProperty(value = "用途")
    private String usageInfo;

    @Schema(description = "备注")
    @ExcelProperty(value = "备注")
    private String notes;

    @Schema(description = "保护等级", example = "1")
    @ExcelProperty(value = "保护等级(0=一级保护野生动物、国家一级保护野生植物,1=二级保护野生动物、国家二级保护野生植物,2=地方重点保护野生动物、非保护植物,3=三有保护动物,4=非保护动物,例如：1,2)")
    private String protectionLevel;

    @Schema(description = "濒危等级", example = "2")
    @ExcelProperty(value = "濒危等级(0=灭绝,1=野生灭绝,2=极危,3=濒危,4=易危,5=近危,6=无危,例如：1,2)")
    private String endangeredLevel;
    
    // 手动添加getter和setter方法，避免Lombok生成的方法无法被识别
    public String getPhylum() {
        return phylum;
    }
    
    public void setPhylum(String phylum) {
        this.phylum = phylum;
    }
    
    public String getClassName() {
        return className;
    }
    
    public void setClassName(String className) {
        this.className = className;
    }
    
    public String getOrderName() {
        return orderName;
    }
    
    public void setOrderName(String orderName) {
        this.orderName = orderName;
    }
    
    public String getFamilyName() {
        return familyName;
    }
    
    public void setFamilyName(String familyName) {
        this.familyName = familyName;
    }
    
    public String getGenusName() {
        return genusName;
    }
    
    public void setGenusName(String genusName) {
        this.genusName = genusName;
    }
    
    public String getChineseName() {
        return chineseName;
    }
    
    public void setChineseName(String chineseName) {
        this.chineseName = chineseName;
    }
    
    public String getSpeciesNameLatin() {
        return speciesNameLatin;
    }
    
    public void setSpeciesNameLatin(String speciesNameLatin) {
        this.speciesNameLatin = speciesNameLatin;
    }
    
    public String getAlias() {
        return alias;
    }
    
    public void setAlias(String alias) {
        this.alias = alias;
    }
    
    public String getMorphology() {
        return morphology;
    }
    
    public void setMorphology(String morphology) {
        this.morphology = morphology;
    }
    
    public String getHabitat() {
        return habitat;
    }
    
    public void setHabitat(String habitat) {
        this.habitat = habitat;
    }
    
    public String getDistributionDescription() {
        return distributionDescription;
    }
    
    public void setDistributionDescription(String distributionDescription) {
        this.distributionDescription = distributionDescription;
    }
    
    public String getUsageInfo() {
        return usageInfo;
    }
    
    public void setUsageInfo(String usageInfo) {
        this.usageInfo = usageInfo;
    }
    
    public String getNotes() {
        return notes;
    }
    
    public void setNotes(String notes) {
        this.notes = notes;
    }
    
    public String getProtectionLevel() {
        return protectionLevel;
    }
    
    public void setProtectionLevel(String protectionLevel) {
        this.protectionLevel = protectionLevel;
    }
    
    public String getEndangeredLevel() {
        return endangeredLevel;
    }
    
    public void setEndangeredLevel(String endangeredLevel) {
        this.endangeredLevel = endangeredLevel;
    }
}
