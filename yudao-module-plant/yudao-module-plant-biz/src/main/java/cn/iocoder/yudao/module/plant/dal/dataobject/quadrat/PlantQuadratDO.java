package cn.iocoder.yudao.module.plant.dal.dataobject.quadrat;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.plant.enums.PlantMonitorTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;

/**
 * 植物样方 DO
 */
@TableName("plant_quadrat")
@KeySequence("plant_quadrat_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantQuadratDO extends TenantBaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    
    /**
     * 样方名称
     */
    private String name;
    
    /**
     * 样方编码
     */
    private String code;
    
    /**
     * 样方类型：1-乔木层，2-灌木层，3-草本层
     *
     * 枚举 {@link PlantMonitorTypeEnum}
     */
    private Integer type;
    
    /**
     * 长度(米)
     */
    private BigDecimal length;
    
    /**
     * 宽度(米)
     */
    private BigDecimal width;
    
    /**
     * 面积(平方米)
     */
    private BigDecimal area;
    
    /**
     * 监测点位ID
     *
     * 关联 {@link cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO#getId()}
     */
    private Long siteId;
    
    /**
     * 描述
     */
    private String description;
    
    // Explicit getters to ensure method references in Mapper compile correctly
    // Some environments may not recognize Lombok-generated methods in method references
    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public String getCode() {
        return this.code;
    }

    public Integer getType() {
        return this.type;
    }

    public Long getSiteId() {
        return this.siteId;
    }
}
