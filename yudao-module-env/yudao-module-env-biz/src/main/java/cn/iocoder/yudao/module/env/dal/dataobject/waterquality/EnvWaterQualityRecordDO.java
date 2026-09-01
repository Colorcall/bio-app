package cn.iocoder.yudao.module.env.dal.dataobject.waterquality;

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
 * 环境-水质监测记录 DO（集中表）
 * 结构与原表 shuizhi_water_quality 一致
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("env_water_quality_record")
public class EnvWaterQualityRecordDO extends TenantBaseDO {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("station_pk_id")
    private Long stationPkId;

    /** 站点名称 */
    @TableField("station_name")
    private String stationName;

    /** 日期 */
    @TableField("record_date")
    private LocalDateTime recordDate;

    /** 电池电压（V） */
    @TableField("battery_voltage_v")
    private BigDecimal batteryVoltageV;

    /** 总溶解固体（g/L） */
    @TableField("total_dissolved_solids_gl")
    private BigDecimal totalDissolvedSolidsGL;

    /** COD(mg/L) */
    @TableField("cod_mg_l")
    private BigDecimal codMgL;

    /** 水温（℃） */
    @TableField("water_temperature_c")
    private BigDecimal waterTemperatureC;

    /** 溶解氧（mg/L） */
    @TableField("dissolved_oxygen_mg_l")
    private BigDecimal dissolvedOxygenMgL;

    /** 浊度(NTU) */
    @TableField("turbidity_ntu")
    private BigDecimal turbidityNtu;

    /** 电导率(mS/cm) */
    @TableField("conductivity_ms_cm")
    private BigDecimal conductivityMsCm;

    /** 叶绿素（μg/L） */
    @TableField("chlorophyll_ug_l")
    private BigDecimal chlorophyllUgL;

    /** 蓝绿藻（μg/L） */
    @TableField("cyanobacteria_ug_l")
    private BigDecimal cyanobacteriaUgL;

    /** PH(°) */
    private BigDecimal ph;

    /** 铵离子（mg/L） */
    @TableField("ammonium_ion_mg_l")
    private BigDecimal ammoniumIonMgL;

    /** 氨氮(mg/L) */
    @TableField("ammonia_nitrogen_mg_l")
    private BigDecimal ammoniaNitrogenMgL;

    /** 盐度(ppt) */
    @TableField("salinity_ppt")
    private BigDecimal salinityPpt;

    /** 悬浮物（mg/L） */
    @TableField("suspended_solids_mg_l")
    private BigDecimal suspendedSolidsMgL;

    /** 透明度（cm） */
    @TableField("transparency_cm")
    private BigDecimal transparencyCm;
}
