package cn.iocoder.yudao.module.bio.dal.dataobject.species;

import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;


import java.time.LocalDateTime;

/**
 * 动物信息 DO
 */
@TableName("bio_animals")
@KeySequence("bio_animals_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioAnimalsDO extends BaseDO {

    @TableField(exist = false)
    private Boolean classificationIncomplete;

    /**
     * 动物ID
     */
    @TableId
    private Long animalId;
    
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
     * 创建者姓名
     */
    private String creatorName;
    
    /**
     * 备注
     */
    private String remark;
    
    /**
     * 外观图片URL
     */
    private String appearanceImageUrl;
    
    /**
     * 头部图片URL
     */
    private String headImageUrl;
    
    /**
     * 身体图片URL
     */
    private String bodyImageUrl;
    
    /**
     * 栖息地图片URL
     */
    private String habitatImageUrl;
    
    /**
     * 四肢图片URL
     */
    private String limpsImageUrl;
    
    /**
     * 尾部图片URL
     */
    private String tailImageUrl;
    
    /**
     * 视频URL列表，逗号分隔
     */
    private String videoUrls;
    
    /**
     * 备注
     */
    private String notes;
    
    /**
     * 记录时间
     */
    private java.time.LocalDateTime recordTime;
    
    // 手动添加必要的getter方法
    public Long getAnimalId() {
        return this.animalId;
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
    public BioAnimalsDO setAnimalId(Long animalId) {
        this.animalId = animalId;
        return this;
    }
    
    public BioAnimalsDO setGenusId(Long genusId) {
        this.genusId = genusId;
        return this;
    }
    
    public BioAnimalsDO setSpeciesNameLatin(String speciesNameLatin) {
        this.speciesNameLatin = speciesNameLatin;
        return this;
    }
    
    public BioAnimalsDO setChineseName(String chineseName) {
        this.chineseName = chineseName;
        return this;
    }
    
    public BioAnimalsDO setAlias(String alias) {
        this.alias = alias;
        return this;
    }
    
    public BioAnimalsDO setMorphology(String morphology) {
        this.morphology = morphology;
        return this;
    }
    
    public BioAnimalsDO setHabitat(String habitat) {
        this.habitat = habitat;
        return this;
    }
    
    public BioAnimalsDO setDistributionDescription(String distributionDescription) {
        this.distributionDescription = distributionDescription;
        return this;
    }
    
    public BioAnimalsDO setUsageInfo(String usageInfo) {
        this.usageInfo = usageInfo;
        return this;
    }
    
    public BioAnimalsDO setProtectionLevel(String protectionLevel) {
        this.protectionLevel = protectionLevel;
        return this;
    }
    
    public BioAnimalsDO setEndangeredLevel(String endangeredLevel) {
        this.endangeredLevel = endangeredLevel;
        return this;
    }
    
    public BioAnimalsDO setDisplayed(Boolean displayed) {
        this.displayed = displayed;
        return this;
    }
    
    public BioAnimalsDO setCreatorName(String creatorName) {
        this.creatorName = creatorName;
        return this;
    }
    
    public BioAnimalsDO setRemark(String remark) {
        this.remark = remark;
        return this;
    }
    
    // 添加6个图片字段的getter和setter方法
    public String getAppearanceImageUrl() {
        return this.appearanceImageUrl;
    }
    
    public BioAnimalsDO setAppearanceImageUrl(String appearanceImageUrl) {
        this.appearanceImageUrl = appearanceImageUrl;
        return this;
    }
    
    public String getHeadImageUrl() {
        return this.headImageUrl;
    }
    
    public BioAnimalsDO setHeadImageUrl(String headImageUrl) {
        this.headImageUrl = headImageUrl;
        return this;
    }
    
    public String getBodyImageUrl() {
        return this.bodyImageUrl;
    }
    
    public BioAnimalsDO setBodyImageUrl(String bodyImageUrl) {
        this.bodyImageUrl = bodyImageUrl;
        return this;
    }
    
    public String getHabitatImageUrl() {
        return this.habitatImageUrl;
    }
    
    public BioAnimalsDO setHabitatImageUrl(String habitatImageUrl) {
        this.habitatImageUrl = habitatImageUrl;
        return this;
    }
    
    public String getLimpsImageUrl() {
        return this.limpsImageUrl;
    }
    
    public BioAnimalsDO setLimpsImageUrl(String limpsImageUrl) {
        this.limpsImageUrl = limpsImageUrl;
        return this;
    }
    
    public String getTailImageUrl() {
        return this.tailImageUrl;
    }
    
    public BioAnimalsDO setTailImageUrl(String tailImageUrl) {
        this.tailImageUrl = tailImageUrl;
        return this;
    }
    
    public BioAnimalsDO setNotes(String notes) {
        this.notes = notes;
        return this;
    }
    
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
    
    public BioAnimalsDO setGenusName(String genusName) {
        this.genusName = genusName;
        return this;
    }
    
    public String getFamilyName() {
        return familyName;
    }
    
    public BioAnimalsDO setFamilyName(String familyName) {
        this.familyName = familyName;
        return this;
    }
    
    public String getOrderName() {
        return orderName;
    }
    
    public BioAnimalsDO setOrderName(String orderName) {
        this.orderName = orderName;
        return this;
    }
    
    public String getClassName() {
        return className;
    }
    
    public BioAnimalsDO setClassName(String className) {
        this.className = className;
        return this;
    }
    
    public String getPhylumName() {
        return phylumName;
    }
    
    public BioAnimalsDO setPhylumName(String phylumName) {
        this.phylumName = phylumName;
        return this;
    }
}
