package cn.iocoder.yudao.module.plant.dal.dataobject.site;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

/**
 * 监测点位 DO
 */
@TableName("plant_monitor_site")
@KeySequence("plant_monitor_site_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantMonitorSiteDO extends TenantBaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 名称
     */
    private String name;
    /**
     * 编码
     */
    private String code;
    /**
     * 监测类型：1-乔木层 2-灌木层 3-草本层
     */
    private Integer type;
    /**
     * 地点名称（分组用，可选）
     */
    private String placeName;
    /**
     * 地点编码（分组用，可选）
     */
    private String placeCode;
    /**
     * 样地面积
     */
    @TableField("area")
    private String plotArea;
    /**
     * 经度
     */
    private Double longitude;
    /**
     * 纬度
     */
    private Double latitude;
    /**
     * 海拔(米)
     */
    private Double altitude;
    /**
     * 描述
     */
    private String description;
    
    // Explicit getters to ensure method references in Mapper compile correctly
    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public String getCode() {
        return this.code;
    }

    public String getPlaceName() {
        return this.placeName;
    }

    public String getPlaceCode() {
        return this.placeCode;
    }

    public String getPlotArea() {
        return this.plotArea;
    }
}
