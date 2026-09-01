package cn.iocoder.yudao.module.bio.dal.dataobject.taxonomy;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 生物目 DO
 */
@TableName("bio_order")
@KeySequence("bio_order_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioOrderDO extends BaseDO {

    /**
     * 目ID
     */
    @TableId
    private Long orderId;
    
    /**
     * 纲ID
     */
    private Long classId;
    
    /**
     * 拉丁名称
     */
    private String orderNameLatin;
    
    /**
     * 中文名称
     */
    private String orderNameChinese;
}
