package cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor;

import lombok.*;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import org.apache.ibatis.type.StringTypeHandler;

/**
 * 鸟类监测 DO
 *
 * @author 芋道源码
 */
@TableName("bird_observation_event")
@KeySequence("bird_observation_event_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class monitorDO extends BaseDO {

    /**
     * 观测事件ID
     */
    @TableId
    private Long id;
    /**
     * 日期
     */
    private LocalDate eventDate;
    /**
     * 观测/记录者
     */
    private String observer;
    /**
     * 地点名称
     */
    private String locationName;
    /**
     * 经度
     */
    private Double longitude;
    /**
     * 纬度
     */
    private Double latitude;
    /**
     * 海拔
     */
    private Double altitude;
    /**
     * 天气
     */
    private String weather;
    /**
     * 温度
     */
    private Double temperature;
    /**
     * 观测目标
     */
    private String observationGoal;
    /**
     * 观测方法
     */
    private String observationMethod;
    /**
     * 观测报告ID
     */
    @TableField(value = "report_id", typeHandler = StringTypeHandler.class)
    private String reportId;
    /**
     * 备注
     */
    private String notes;
    /**
     * 附件URLs(逗号分隔)
     */
    private String attachmentUrls;
    /**
     * 租户编号
     */
    private Long tenantId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public String getObserver() {
        return observer;
    }

    public void setObserver(String observer) {
        this.observer = observer;
    }

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getAltitude() {
        return altitude;
    }

    public void setAltitude(Double altitude) {
        this.altitude = altitude;
    }

    public String getWeather() {
        return weather;
    }

    public void setWeather(String weather) {
        this.weather = weather;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public String getObservationGoal() {
        return observationGoal;
    }

    public void setObservationGoal(String observationGoal) {
        this.observationGoal = observationGoal;
    }

    public String getObservationMethod() {
        return observationMethod;
    }

    public void setObservationMethod(String observationMethod) {
        this.observationMethod = observationMethod;
    }

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getAttachmentUrls() {
        return attachmentUrls;
    }

    public void setAttachmentUrls(String attachmentUrls) {
        this.attachmentUrls = attachmentUrls;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

}