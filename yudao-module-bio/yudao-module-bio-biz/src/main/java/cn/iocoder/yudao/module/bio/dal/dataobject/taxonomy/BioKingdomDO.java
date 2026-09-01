package cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 生物界 DO
 */
@TableName("bio_kingdom")
@KeySequence("bio_kingdom_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioKingdomDO extends BaseDO {

    /**
     * 界ID
     */
    @TableId
    private Long kingdomId;
    
    /**
     * 拉丁名称
     */
    private String kingdomNameLatin;
    
    /**
     * 中文名称
     */
    private String kingdomNameChinese;
    
    /**
     * 描述
     */
    private String description;
    
    // 手动添加getter方法，避免Lombok生成的方法无法被识别
    public Long getKingdomId() {
        return kingdomId;
    }
    
    // 添加缺失的getter方法
    public String getKingdomNameLatin() {
        return kingdomNameLatin;
    }
    
    public String getKingdomNameChinese() {
        return kingdomNameChinese;
    }
    
    public String getDescription() {
        return description;
    }
}
