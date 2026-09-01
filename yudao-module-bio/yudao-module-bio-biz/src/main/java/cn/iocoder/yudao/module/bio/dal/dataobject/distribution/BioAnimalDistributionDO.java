package cn.iocoder.yudao.module.bio.dal.dataobject.distribution;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 动物分布信息 DO
 */
@TableName("bio_animal_distribution")
@KeySequence("bio_animal_distribution_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class BioAnimalDistributionDO extends BaseDO {

    /**
     * 分布ID
     */
    @TableId
    private Long distributionId;
    
    /**
     * 动物ID
     */
    private Long animalId;
    
    /**
     * 省份
     */
    private String province;
    
    /**
     * 城市
     */
    private String city;
    
    /**
     * 县区
     */
    private String county;
    
    /**
     * 纬度
     */
    private Double latitude;
    
    /**
     * 经度
     */
    private Double longitude;
    
    /**
     * 数量
     */
    private Integer count;
    
    /**
     * 记录时间
     */
    private LocalDateTime recordDate;
    
    /**
     * 记录人
     */
    private String recorder;
}
