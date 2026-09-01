package cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor;

import lombok.*;
import java.util.*;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 兽类监测 DO
 *
 * 对应表 monitor_record_main
 */
@TableName("monitor_record_main")
@KeySequence("monitor_record_main_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MammalMonitorDO extends BaseDO {

    /**
     * 监测记录ID
     */
    @TableId
    private Long id;
    /**
     * 记录编号
     */
    private String recordCode;
    /**
     * 调查类型(样线调查/红外相机)
     */
    private String surveyType;
    /**
     * 调查日期时间
     */
    private LocalDateTime surveyDate;
    /**
     * 记录人
     */
    private String noteTaker;
    /**
     * 调查地点名称
     */
    private String surveyLocation;
    /**
     * 样线编号
     */
    private String sampleLinenumber;
    /**
     * 样线起点经纬度
     */
    private String longitudeLatitudeStartingPointSpline;
    /**
     * 样线终点经纬度
     */
    private String longitudeLatitudeSampleLineStop;
    /**
     * 监测区域/栅格
     */
    private String monitoringArea;
    /**
     * 栖息生境
     */
    private String habitat;
    /**
     * 天气
     */
    private String weather;
    /**
     * 备注
     */
    private String notes;
    /**
     * 附件URLs(逗号分隔)
     */
    private String attachmentUrls;

    // 显式提供 getter/setter，避免编译阶段 Lombok 处理异常导致方法引用找不到

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRecordCode() {
        return recordCode;
    }

    public void setRecordCode(String recordCode) {
        this.recordCode = recordCode;
    }

    public String getSurveyType() {
        return surveyType;
    }

    public void setSurveyType(String surveyType) {
        this.surveyType = surveyType;
    }

    public LocalDateTime getSurveyDate() {
        return surveyDate;
    }

    public void setSurveyDate(LocalDateTime surveyDate) {
        this.surveyDate = surveyDate;
    }

    public String getNoteTaker() {
        return noteTaker;
    }

    public void setNoteTaker(String noteTaker) {
        this.noteTaker = noteTaker;
    }

    public String getSurveyLocation() {
        return surveyLocation;
    }

    public void setSurveyLocation(String surveyLocation) {
        this.surveyLocation = surveyLocation;
    }

    public String getSampleLinenumber() {
        return sampleLinenumber;
    }

    public void setSampleLinenumber(String sampleLinenumber) {
        this.sampleLinenumber = sampleLinenumber;
    }

    public String getLongitudeLatitudeStartingPointSpline() {
        return longitudeLatitudeStartingPointSpline;
    }

    public void setLongitudeLatitudeStartingPointSpline(String longitudeLatitudeStartingPointSpline) {
        this.longitudeLatitudeStartingPointSpline = longitudeLatitudeStartingPointSpline;
    }

    public String getLongitudeLatitudeSampleLineStop() {
        return longitudeLatitudeSampleLineStop;
    }

    public void setLongitudeLatitudeSampleLineStop(String longitudeLatitudeSampleLineStop) {
        this.longitudeLatitudeSampleLineStop = longitudeLatitudeSampleLineStop;
    }

    public String getMonitoringArea() {
        return monitoringArea;
    }

    public void setMonitoringArea(String monitoringArea) {
        this.monitoringArea = monitoringArea;
    }

    public String getHabitat() {
        return habitat;
    }

    public void setHabitat(String habitat) {
        this.habitat = habitat;
    }

    public String getWeather() {
        return weather;
    }

    public void setWeather(String weather) {
        this.weather = weather;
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
}