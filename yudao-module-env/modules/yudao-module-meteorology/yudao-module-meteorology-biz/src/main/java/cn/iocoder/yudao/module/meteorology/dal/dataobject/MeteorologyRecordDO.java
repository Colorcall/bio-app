package cn.iocoder.yudao.module.meteorology.dal.dataobject;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.apache.ibatis.type.Alias;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 气象监测记录 DO
 */
@TableName("meteorology_record")
@Alias("MeteorologyGeneralRecordDO")
public class MeteorologyRecordDO extends TenantBaseDO {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 站点标识（设备ID） */
    @TableField("station_id")
    @ExcelProperty("站点标识")
    private String stationId;

    /** 站点ID */
    @TableField("station_pk_id")
    private Long stationPkId;

    /** 站点名称（如：抓吉/四合） */
    @TableField("station_name")
    @ExcelProperty("站点名称")
    private String stationName;

    /** 日期 */
    @TableField("record_date")
    @ExcelProperty("日期")
    private LocalDateTime recordDate;

    /** 电池电压（V） */
    @TableField("battery_voltage_v")
    @ExcelProperty("电池电压(V)")
    private BigDecimal batteryVoltageV;

    /** 风向（°） */
    @TableField("wind_direction_deg")
    @ExcelProperty("风向(°)")
    private BigDecimal windDirectionDeg;

    /** 大气压力（hpa） */
    @TableField("atmospheric_pressure_hpa")
    @ExcelProperty("大气压力(hpa)")
    private BigDecimal atmosphericPressureHpa;

    /** 空气温度（℃） */
    @TableField("air_temperature_c")
    @ExcelProperty("空气温度(℃)")
    private BigDecimal airTemperatureC;

    /** 空气湿度（%） */
    @TableField("air_humidity_pct")
    @ExcelProperty("空气湿度(%)")
    private BigDecimal airHumidityPct;

    /** 风速（m/s） */
    @TableField("wind_speed_ms")
    @ExcelProperty("风速(m/s)")
    private BigDecimal windSpeedMs;

    /** 雨量（mm） */
    @TableField("rainfall_mm")
    @ExcelProperty("雨量(mm)")
    private BigDecimal rainfallMm;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStationId() {
        return stationId;
    }

    public void setStationId(String stationId) {
        this.stationId = stationId;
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

    public LocalDateTime getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDateTime recordDate) {
        this.recordDate = recordDate;
    }

    public BigDecimal getBatteryVoltageV() {
        return batteryVoltageV;
    }

    public void setBatteryVoltageV(BigDecimal batteryVoltageV) {
        this.batteryVoltageV = batteryVoltageV;
    }

    public BigDecimal getWindDirectionDeg() {
        return windDirectionDeg;
    }

    public void setWindDirectionDeg(BigDecimal windDirectionDeg) {
        this.windDirectionDeg = windDirectionDeg;
    }

    public BigDecimal getAtmosphericPressureHpa() {
        return atmosphericPressureHpa;
    }

    public void setAtmosphericPressureHpa(BigDecimal atmosphericPressureHpa) {
        this.atmosphericPressureHpa = atmosphericPressureHpa;
    }

    public BigDecimal getAirTemperatureC() {
        return airTemperatureC;
    }

    public void setAirTemperatureC(BigDecimal airTemperatureC) {
        this.airTemperatureC = airTemperatureC;
    }

    public BigDecimal getAirHumidityPct() {
        return airHumidityPct;
    }

    public void setAirHumidityPct(BigDecimal airHumidityPct) {
        this.airHumidityPct = airHumidityPct;
    }

    public BigDecimal getWindSpeedMs() {
        return windSpeedMs;
    }

    public void setWindSpeedMs(BigDecimal windSpeedMs) {
        this.windSpeedMs = windSpeedMs;
    }

    public BigDecimal getRainfallMm() {
        return rainfallMm;
    }

    public void setRainfallMm(BigDecimal rainfallMm) {
        this.rainfallMm = rainfallMm;
    }
}
