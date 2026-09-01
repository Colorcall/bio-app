package cn.iocoder.yudao.module.env.dal.dataobject.station;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 环境监测站点 DO
 *
 * @author 芋道源码
 */
@TableName("webgis_environmental_monitoring_station")
@KeySequence("webgis_environmental_monitoring_station_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvironmentalMonitoringStationDO extends BaseDO {

    /**
     * 站点ID
     */
    @TableId
    private Long id;
    /**
     * 站点名称
     */
    private String name;
    /**
     * 监测站类型
     */
    private String stationType;
    /**
     * 建设单位
     */
    private String location;
    /**
     * 维修次数
     */
    private Integer maintenanceFrequency;
    /**
     * 使用日期
     */
    private LocalDate usageDate;
    /**
     * 附属物
     */
    private String attachment;
    /**
     * 经度
     */
    private BigDecimal longitude;
    /**
     * 纬度
     */
    private BigDecimal latitude;
    /**
     * 状态(0:停用 1:启用)
     */
    private Integer status;
    /**
     * 备注
     */
    private String remark;

    // 手动添加 getter 方法以解决 Lombok 编译问题
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getStationType() {
        return stationType;
    }

    public String getLocation() {
        return location;
    }

    public Integer getMaintenanceFrequency() {
        return maintenanceFrequency;
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public String getAttachment() {
        return attachment;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public Integer getStatus() {
        return status;
    }

    public String getRemark() {
        return remark;
    }

}
