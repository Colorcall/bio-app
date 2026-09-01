package cn.iocoder.yudao.module.plant.dal.dataobject.monitor;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import cn.iocoder.yudao.module.plant.enums.PlantMonitorTypeEnum;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 植物监测记录主表 DO
 * 完整重构：采用关系型数据库设计，物种数据存储在对应的从表中
 */
@TableName("plant_monitor_record")
@KeySequence("plant_monitor_record_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantMonitorRecordDO extends TenantBaseDO {

    /**
     * 记录ID
     */
    @TableId
    private Long id;
    
    /**
     * 监测点位ID（冗余字段，便于查询）
     *
     * 关联 {@link cn.iocoder.yudao.module.plant.dal.dataobject.site.PlantMonitorSiteDO#getId()}
     */
    private Long siteId;
    
    /**
     * 样方ID
     *
     * 关联 {@link cn.iocoder.yudao.module.plant.dal.dataobject.quadrat.PlantQuadratDO#getId()}
     */
    private Long quadratId;
    
    /**
     * 地点名称
     */
    private String placeName;
    
    /**
     * 样地编号
     */
    private String placeCode;
    
    /**
     * 样方编号
     */
    private String quadratCode;
    
    /**
     * 样方大小（长×宽），原始文本
     */
    private String quadratSize;

    /**
     * 样地面积，原始文本
     */
    private String plotArea;
    
    /**
     * 经度（原始文本）
     */
    private String longitude;
    
    /**
     * 纬度（原始文本）
     */
    private String latitude;
    
    /**
     * 海拔（原始文本）
     */
    private String altitude;
    
    /**
     * 监测类型：1-乔木层，2-灌木层，3-草本层
     *
     * 枚举 {@link PlantMonitorTypeEnum}
     */
    private Integer type;
    
    /**
     * 监测时间
     */
    private LocalDateTime monitorTime;
    
    /**
     * 天气情况
     */
    private String weather;
    
    /**
     * 监测人员（逗号分隔）
     */
    private String monitorUser;
    
    /**
     * 样方照片路径
     */
    private String samplePhoto;
    
    /**
     * 备注
     */
    private String remark;
    
    /**
     * 监测数据 JSON（包含站点/样地/样方等基础信息与前端扩展字段）
     */
    private String monitorData;
    
    // Explicit getters to ensure method references in Mapper compile correctly
    // Some environments may not recognize Lombok-generated methods in method references
    public Long getId() { return this.id; }
    public Long getSiteId() { return this.siteId; }
    public Long getQuadratId() { return this.quadratId; }
    public Integer getType() { return this.type; }
    public LocalDateTime getMonitorTime() { return this.monitorTime; }
    public String getWeather() { return this.weather; }
    public String getMonitorUser() { return this.monitorUser; }
    public String getSamplePhoto() { return this.samplePhoto; }
    public String getRemark() { return this.remark; }
    public String getMonitorData() { return this.monitorData; }
    public String getPlaceName() { return this.placeName; }
    public String getPlaceCode() { return this.placeCode; }
    public String getPlotArea() { return this.plotArea; }
}
