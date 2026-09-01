package cn.iocoder.yudao.module.env.dal.dataobject.hydrology;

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
 * 环境-水文监测记录 DO（集中表）
 * 结构与原表 sw_hydrology_record 一致
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("env_hydrology_record")
public class EnvHydrologyRecordDO extends TenantBaseDO {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("station_pk_id")
    private Long stationPkId;

    /** 日期 */
    @TableField("record_date")
    private LocalDateTime recordDate;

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
}
