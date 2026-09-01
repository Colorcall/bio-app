package cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 生物属 DO
 */
@TableName("bio_genus")
@KeySequence("bio_genus_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioGenusDO extends BaseDO {

    /**
     * 属ID
     */
    @TableId
    private Long genusId;
    
    /**
     * 科ID
     */
    private Long familyId;
    
    // 手动添加 getter 方法
    public Long getFamilyId() {
        return familyId;
    }
    
    /**
     * 拉丁名称
     */
    private String genusNameLatin;
    
    // 手动添加 getter 方法
    public String getGenusNameLatin() {
        return genusNameLatin;
    }
    
    /**
     * 中文名称
     */
    private String genusNameChinese;
    
    // 手动添加 getter 方法
    public String getGenusNameChinese() {
        return genusNameChinese;
    }
    
    // 手动添加getter和setter方法，避免Lombok生成的方法无法被识别
    public Long getGenusId() {
        return genusId;
    }
    
    public void setGenusId(Long genusId) {
        this.genusId = genusId;
    }
}
