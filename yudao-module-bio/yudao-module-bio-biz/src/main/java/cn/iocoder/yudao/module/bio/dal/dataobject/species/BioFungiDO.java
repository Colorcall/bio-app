package cn.iocoder.yudao.module.bio.dal.dataobject.species;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 真菌信息 DO
 */
@TableName("bio_fungi")
@KeySequence("bio_fungi_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioFungiDO extends BaseDO {

    /**
     * 真菌ID
     */
    @TableId
    private Long fungiId;
    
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
     * 真菌图片URL（逗号分隔，支持多张）
     */
    @TableField("image_url")
    private String fungiImageUrl;
    
    /**
     * 备注
     */
    private String notes;

    /**
     * 记录时间
     */
    private java.time.LocalDateTime recordTime;

    // ========== 分类层级字段（导出使用，非数据库字段） ==========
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

    // Getter / Setter（为兼容 MapStruct/导出逻辑，显式提供）
    public String getGenusName() {
        return genusName;
    }

    public BioFungiDO setGenusName(String genusName) {
        this.genusName = genusName;
        return this;
    }

    public String getFamilyName() {
        return familyName;
    }

    public BioFungiDO setFamilyName(String familyName) {
        this.familyName = familyName;
        return this;
    }

    public String getOrderName() {
        return orderName;
    }

    public BioFungiDO setOrderName(String orderName) {
        this.orderName = orderName;
        return this;
    }

    public String getClassName() {
        return className;
    }

    public BioFungiDO setClassName(String className) {
        this.className = className;
        return this;
    }

    public String getPhylumName() {
        return phylumName;
    }

    public BioFungiDO setPhylumName(String phylumName) {
        this.phylumName = phylumName;
        return this;
    }
}
