package cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 生物科 DO
 */
@TableName("bio_family")
@KeySequence("bio_family_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioFamilyDO extends BaseDO {

    /**
     * 科ID
     */
    @TableId
    private Long familyId;
    
    /**
     * 目ID
     */
    private Long orderId;
    
    /**
     * 拉丁名称
     */
    private String familyNameLatin;
    
    /**
     * 中文名称
     */
    private String familyNameChinese;
}
