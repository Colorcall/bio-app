package cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 生物门 DO
 */
@TableName("bio_phylum")
@KeySequence("bio_phylum_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioPhylumDO extends BaseDO {

    /**
     * 门ID
     */
    @TableId
    private Long phylumId;
    
    /**
     * 界ID
     */
    private Long kingdomId;
    
    /**
     * 拉丁名称
     */
    private String phylumNameLatin;
    
    /**
     * 中文名称
     */
    private String phylumNameChinese;
    
    /**
     * 描述
     */
    private String description;
}
