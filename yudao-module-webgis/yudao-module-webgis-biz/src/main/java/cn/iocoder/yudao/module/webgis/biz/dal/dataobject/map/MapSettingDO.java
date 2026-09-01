package cn.iocoder.yudao.module.webgis.biz.dal.dataobject.map;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

/**
 * 地图设置 DO
 * 
 * @author Cascade
 */
@TableName("webgis_map_setting")
@KeySequence("webgis_map_setting_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MapSettingDO extends TenantBaseDO {

    /**
     * 地图设置编号
     */
    @TableId
    private Long id;
    /**
     * 地图名称
     */
    private String name;
    /**
     * 初始中心点经度
     */
    private Double centerLongitude;
    /**
     * 初始中心点纬度
     */
    private Double centerLatitude;
    /**
     * 初始缩放级别
     */
    private Integer zoomLevel;
    /**
     * 默认底图类型
     */
    private String basemapType;

    /**
     * 地图引擎类型（arcgis、geoserver-leaflet 等）
     */
    @com.baomidou.mybatisplus.annotation.TableField(value = "engine_type")
    private String engineType;
    /**
     * 是否启用
     */
    private Boolean enabled;
    /**
     * 是否默认
     */
    @com.baomidou.mybatisplus.annotation.TableField(value = "is_default")
    private Boolean defaultFlag;
    /**
     * 备注
     */
    private String remark;

}
