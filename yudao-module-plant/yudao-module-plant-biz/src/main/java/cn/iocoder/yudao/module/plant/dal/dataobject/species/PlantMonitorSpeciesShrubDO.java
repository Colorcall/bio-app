package cn.iocoder.yudao.module.plant.dal.dataobject.species;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;

/**
 * 灌木层物种监测 DO
 * 
 * @author 系统
 */
@TableName("plant_monitor_species_shrub")
@KeySequence("plant_monitor_species_shrub_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantMonitorSpeciesShrubDO extends TenantBaseDO {

    /**
     * 记录ID
     */
    @TableId
    private Long id;
    
    /**
     * 监测记录ID
     * 
     * 关联 {@link cn.iocoder.yudao.module.plant.dal.dataobject.monitor.PlantMonitorRecordDO#getId()}
     */
    private Long recordId;
    
    /**
     * 植物ID（引用bio.sql中Plants表）
     */
    private Integer plantId;
    
    /**
     * 中文名（冗余字段，便于导出）
     */
    private String plantNameCn;
    
    /**
     * 拉丁名（冗余字段，便于导出）
     */
    private String plantNameLat;
    
    /**
     * 株丛数
     */
    private Integer clusterCount;
    
    /**
     * 最大基径(cm)
     */
    private BigDecimal maxBaseDiameter;
    
    /**
     * 平均基径(cm)
     */
    private BigDecimal avgBaseDiameter;
    
    /**
     * 盖度(%)
     */
    private BigDecimal coverage;
    
    /**
     * 最大高度(m)
     */
    private BigDecimal maxHeight;
    
    /**
     * 平均高度(m)
     */
    private BigDecimal avgHeight;
    
    /**
     * 物候期
     */
    private String phenology;
    
    /**
     * 照片文件名
     */
    private String photoName;
    
    /**
     * 备注
     */
    private String remark;
    
    // Explicit getters to ensure method references in Mapper compile correctly
    public Long getRecordId() {
        return this.recordId;
    }

    public Integer getPlantId() {
        return this.plantId;
    }
}
