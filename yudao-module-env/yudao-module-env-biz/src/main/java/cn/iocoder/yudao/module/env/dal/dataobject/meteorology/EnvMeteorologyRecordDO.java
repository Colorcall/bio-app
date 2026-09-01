package cn.iocoder.yudao.module.env.dal.dataobject.meteorology;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 环境-气象监测记录 DO（集中表）
 * 结构与原表 meteorology_record 一致
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("env_meteorology_record")
public class EnvMeteorologyRecordDO extends TenantBaseDO {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 关联站点主键 ID */
    @TableField("station_pk_id")
    private Long stationPkId;

    /** 站点标识（设备ID） */
    @TableField("station_id")
    private String stationId;

    /** 站点名称 */
    @TableField("station_name")
    private String stationName;

    /** 日期 */
    @TableField("record_date")
    private LocalDateTime recordDate;

    /** 电池电压（V） */
    @TableField("battery_voltage_v")
    private BigDecimal batteryVoltageV;

    /** 风向（°） */
    @TableField("wind_direction_deg")
    private BigDecimal windDirectionDeg;

    /** 大气压力（hpa） */
    @TableField("atmospheric_pressure_hpa")
    private BigDecimal atmosphericPressureHpa;

    /** 空气温度（℃） */
    @TableField("air_temperature_c")
    private BigDecimal airTemperatureC;

    /** 空气湿度（%） */
    @TableField("air_humidity_pct")
    private BigDecimal airHumidityPct;

    /** 风速（m/s） */
    @TableField("wind_speed_ms")
    private BigDecimal windSpeedMs;

    /** 雨量（mm） */
    @TableField("rainfall_mm")
    private BigDecimal rainfallMm;
}
