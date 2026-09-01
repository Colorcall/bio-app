package cn.iocoder.yudao.module.webgis.biz.dal.dataobject.layer;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

/**
 * 图层 DO
 * 
 * @author Cascade
 */
@TableName("webgis_layer")
@KeySequence("webgis_layer_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LayerDO extends TenantBaseDO {

    /**
     * 图层编号
     */
    @TableId
    private Long id;
    
    /**
     * 图层名称
     */
    private String name;
    
    /**
     * 图层类型
     */
    private String type;
    
    /**
     * 提供方类型（arcgis、geoserver 等）
     */
    private String providerType;
    
    /**
     * 服务类型（wms、wfs、wmts 等）
     */
    private String serviceType;
    
    /**
     * GeoServer 工作空间
     */
    private String workspace;
    
    /**
     * GeoServer 图层名称
     */
    private String layerName;
    
    /**
     * 图层URL地址
     */
    private String url;
    
    /**
     * 显示顺序
     */
    @TableField("`order`")
    private Integer order;
    
    /**
     * 是否可见
     */
    private Boolean visible;
    
    /**
     * 图层配置，JSON格式
     */
    private String config;
    
    /**
     * 关联的数据源ID
     */
    private Long datasourceId;
    
    // ==================== Temporal Layer Support ====================
    
    /**
     * 是否支持时序查询
     */
    private Boolean timeEnabled;
    
    /**
     * 时间维度名称
     */
    private String timeDimensionName;
    
    /**
     * 时间范围开始
     */
    private java.time.LocalDateTime timeStart;
    
    /**
     * 时间范围结束
     */
    private java.time.LocalDateTime timeEnd;
    
    /**
     * 默认时间
     */
    private java.time.LocalDateTime timeDefault;
    
    /**
     * 时间分辨率: hour/day/week/month/year
     */
    private String timeResolution;
    
    /**
     * 预定义时间步长(JSON数组)
     */
    private String timeSteps;
    
    /**
     * 时间单位格式
     */
    private String timeUnits;
}
