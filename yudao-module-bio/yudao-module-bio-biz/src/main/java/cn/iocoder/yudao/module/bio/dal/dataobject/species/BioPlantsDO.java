package cn.iocoder.yudao.module.bio.dal.dataobject.species;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 植物信息 DO
 */
@TableName("bio_plants")
@KeySequence("bio_plants_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioPlantsDO extends BaseDO {

    @TableField(exist = false)
    private Boolean classificationIncomplete;

    /**
     * 植物ID
     */
    @TableId
    private Integer plantId;
    
    /**
     * 属ID
     */
    private Long genusId;
    
    /**
     * 物种拉丁名
     */
    private String speciesNameLatin;
    
    /**
     * 中文名称
     */
    private String chineseName;
    
    /**
     * 别名
     */
    private String alias;
    
    /**
     * 形态特征
     */
    private String morphology;
    
    /**
     * 栖息地
     */
    private String habitat;
    
    /**
     * 分布描述
     */
    private String distributionDescription;
    
    /**
     * 用途
     */
    private String usageInfo;
    
    /**
     * 保护级别
     */
    private String protectionLevel;
    
    /**
     * 濒危等级
     */
    private String endangeredLevel;
    
    /**
     * 是否显示
     */
    private Boolean displayed;
    
    /**
     * 创建者名称
     */
    private String creatorName;
    
    /**
     * 备注信息
     */
    private String remark;
    
    /**
     * 群落图片URL
     */
    private String communityImageUrl;
    
    /**
     * 叶部图片URL
     */
    private String leafImageUrl;
    
    /**
     * 根部图片URL
     */
    private String rootImageUrl;
    
    /**
     * 茎部图片URL
     */
    private String stemImageUrl;
    
    /**
     * 花朵图片URL
     */
    private String flowerImageUrl;
    
    /**
     * 果实图片URL
     */
    private String fruitImageUrl;
    
    /**
     * 全株图片URL
     */
    private String wholeImageUrl;
    
    /**
     * 备注
     */
    private String notes;
    
    /**
     * 记录时间
     */
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private java.time.LocalDateTime recordTime;
    
    // 手动添加必要的getter方法
    public Integer getPlantId() {
        return this.plantId;
    }
    
    public Boolean getDisplayed() {
        return this.displayed;
    }
    
    public Long getGenusId() {
        return this.genusId;
    }
    
    public String getEndangeredLevel() {
        return this.endangeredLevel;
    }
    
    public String getSpeciesNameLatin() {
        return this.speciesNameLatin;
    }
    
    public String getChineseName() {
        return this.chineseName;
    }
    
    public String getAlias() {
        return this.alias;
    }
    
    public String getProtectionLevel() {
        return this.protectionLevel;
    }
    
    // 添加必要的setter方法
    public BioPlantsDO setPlantId(Integer plantId) {
        this.plantId = plantId;
        return this;
    }
    
    public BioPlantsDO setGenusId(Long genusId) {
        this.genusId = genusId;
        return this;
    }
    
    public BioPlantsDO setSpeciesNameLatin(String speciesNameLatin) {
        this.speciesNameLatin = speciesNameLatin;
        return this;
    }
    
    public BioPlantsDO setChineseName(String chineseName) {
        this.chineseName = chineseName;
        return this;
    }
    
    public BioPlantsDO setAlias(String alias) {
        this.alias = alias;
        return this;
    }
    
    public BioPlantsDO setMorphology(String morphology) {
        this.morphology = morphology;
        return this;
    }
    
    public BioPlantsDO setHabitat(String habitat) {
        this.habitat = habitat;
        return this;
    }
    
    public BioPlantsDO setDistributionDescription(String distributionDescription) {
        this.distributionDescription = distributionDescription;
        return this;
    }
    
    public BioPlantsDO setUsageInfo(String usageInfo) {
        this.usageInfo = usageInfo;
        return this;
    }
    
    public BioPlantsDO setProtectionLevel(String protectionLevel) {
        this.protectionLevel = protectionLevel;
        return this;
    }
    
    public BioPlantsDO setEndangeredLevel(String endangeredLevel) {
        this.endangeredLevel = endangeredLevel;
        return this;
    }
    
    public BioPlantsDO setDisplayed(Boolean displayed) {
        this.displayed = displayed;
        return this;
    }
    
    public BioPlantsDO setCreatorName(String creatorName) {
        this.creatorName = creatorName;
        return this;
    }
    
    public BioPlantsDO setRemark(String remark) {
        this.remark = remark;
        return this;
    }
    
    public BioPlantsDO setCommunityImageUrl(String communityImageUrl) {
        this.communityImageUrl = communityImageUrl;
        return this;
    }
    
    public BioPlantsDO setLeafImageUrl(String leafImageUrl) {
        this.leafImageUrl = leafImageUrl;
        return this;
    }
    
    public BioPlantsDO setRootImageUrl(String rootImageUrl) {
        this.rootImageUrl = rootImageUrl;
        return this;
    }
    
    public BioPlantsDO setStemImageUrl(String stemImageUrl) {
        this.stemImageUrl = stemImageUrl;
        return this;
    }
    
    public BioPlantsDO setFlowerImageUrl(String flowerImageUrl) {
        this.flowerImageUrl = flowerImageUrl;
        return this;
    }
    
    public BioPlantsDO setFruitImageUrl(String fruitImageUrl) {
        this.fruitImageUrl = fruitImageUrl;
        return this;
    }
    
    public BioPlantsDO setWholeImageUrl(String wholeImageUrl) {
        this.wholeImageUrl = wholeImageUrl;
        return this;
    }
    
    public BioPlantsDO setNotes(String notes) {
        this.notes = notes;
        return this;
    }
    
    // 分类层级字段 - 用于导出时映射SQL查询别名，非数据库字段
    /**
     * 属名称 (来自bio_classification表)
     */
    @TableField(exist = false)
    private String genusName;
    
    /**
     * 科名称 (来自bio_classification表)
     */
    @TableField(exist = false)
    private String familyName;
    
    /**
     * 目名称 (来自bio_classification表)
     */
    @TableField(exist = false)
    private String orderName;
    
    /**
     * 纲名称 (来自bio_classification表)
     */
    @TableField(exist = false)
    private String className;
    
    /**
     * 门名称 (来自bio_classification表)
     */
    @TableField(exist = false)
    private String phylumName;
    
    // Getter和Setter方法
    public String getGenusName() {
        return genusName;
    }
    
    public BioPlantsDO setGenusName(String genusName) {
        this.genusName = genusName;
        return this;
    }
    
    public String getFamilyName() {
        return familyName;
    }
    
    public BioPlantsDO setFamilyName(String familyName) {
        this.familyName = familyName;
        return this;
    }
    
    public String getOrderName() {
        return orderName;
    }
    
    public BioPlantsDO setOrderName(String orderName) {
        this.orderName = orderName;
        return this;
    }
    
    public String getClassName() {
        return className;
    }
    
    public BioPlantsDO setClassName(String className) {
        this.className = className;
        return this;
    }
    
    public String getPhylumName() {
        return phylumName;
    }
    
    public BioPlantsDO setPhylumName(String phylumName) {
        this.phylumName = phylumName;
        return this;
    }
}
