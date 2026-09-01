package cn.iocoder.yudao.module.sw.dal.dataobject.hydrology;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 水文监测记录 DO
 */
@TableName("sw_hydrology_record")
public class HydrologyRecordDO extends TenantBaseDO {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 日期 */
    @TableField("record_date")
    private LocalDateTime recordDate;

    /** 站点ID */
    @TableField("station_pk_id")
    private Long stationPkId;

    /** 站点名称 */
    @TableField("station_name")
    private String stationName;

    /** 电池电压（V） */
    @TableField("battery_voltage_v")
    private BigDecimal batteryVoltageV;

    /** 累计流量（m³） */
    @TableField("cumulative_flow_m3")
    private BigDecimal cumulativeFlowM3;

    /** 平均流速（m/s） */
    @TableField("average_velocity_ms")
    private BigDecimal averageVelocityMs;

    /** 平均流量（m³/s） */
    @TableField("average_flow_m3s")
    private BigDecimal averageFlowM3s;

    /** 水深（m） */
    @TableField("water_depth_m")
    private BigDecimal waterDepthM;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDateTime recordDate) {
        this.recordDate = recordDate;
    }

    public Long getStationPkId() {
        return stationPkId;
    }

    public void setStationPkId(Long stationPkId) {
        this.stationPkId = stationPkId;
    }

    public String getStationName() {
        return stationName;
    }

    public void setStationName(String stationName) {
        this.stationName = stationName;
    }

    public BigDecimal getBatteryVoltageV() {
        return batteryVoltageV;
    }

    public void setBatteryVoltageV(BigDecimal batteryVoltageV) {
        this.batteryVoltageV = batteryVoltageV;
    }

    public BigDecimal getCumulativeFlowM3() {
        return cumulativeFlowM3;
    }

    public void setCumulativeFlowM3(BigDecimal cumulativeFlowM3) {
        this.cumulativeFlowM3 = cumulativeFlowM3;
    }

    public BigDecimal getAverageVelocityMs() {
        return averageVelocityMs;
    }

    public void setAverageVelocityMs(BigDecimal averageVelocityMs) {
        this.averageVelocityMs = averageVelocityMs;
    }

    public BigDecimal getAverageFlowM3s() {
        return averageFlowM3s;
    }

    public void setAverageFlowM3s(BigDecimal averageFlowM3s) {
        this.averageFlowM3s = averageFlowM3s;
    }

    public BigDecimal getWaterDepthM() {
        return waterDepthM;
    }

    public void setWaterDepthM(BigDecimal waterDepthM) {
        this.waterDepthM = waterDepthM;
    }
}
