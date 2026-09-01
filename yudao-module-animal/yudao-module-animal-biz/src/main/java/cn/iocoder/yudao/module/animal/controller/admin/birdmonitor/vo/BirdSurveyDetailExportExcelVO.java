package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 鸟类监测导出 VO（主表 + 样点/样线/分区观测细节）")
@Data
public class BirdSurveyDetailExportExcelVO {

    @ExcelIgnore
    private Long eventId;

    @ExcelProperty("观测报告ID")
    private String reportId;

    @ExcelProperty("日期")
    private LocalDate eventDate;

    @ExcelProperty("观测/记录者")
    private String observer;

    @ExcelProperty("地点名称")
    private String locationName;

    @ExcelProperty("经度")
    private Double longitude;

    @ExcelProperty("纬度")
    private Double latitude;

    @ExcelProperty("海拔")
    private Double altitude;

    @ExcelProperty("天气")
    private String weather;

    @ExcelProperty("温度")
    private Double temperature;

    @ExcelProperty("观测目标")
    private String observationGoal;

    @ExcelProperty("观测方法")
    private String observationMethod;

    @ExcelProperty("备注")
    private String notes;

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

    // ========== 样点/样线/分区观测细节字段 ==========

    @ExcelProperty("样方/线/点编号")
    private String sampleCode;

    @ExcelProperty("生境类型")
    private String habitatType;

    @ExcelProperty("人为干扰类型")
    private String disturbanceType;

    @ExcelProperty("人为干扰强度")
    private String disturbanceIntensity;

    @ExcelProperty("开始时间")
    private String startTime;

    @ExcelProperty("结束时间")
    private String endTime;

    @ExcelProperty("拉丁名")
    private String latinName;

    @ExcelProperty("种名")
    private String scientificName;

    @ExcelProperty("animal_id")
    private Integer animalId;

    @ExcelProperty("科")
    private String familyName;

    @ExcelProperty("目")
    private String orderName;

    @ExcelProperty("保护级别")
    private String protectionLevel;

    @ExcelProperty("数量(成体)")
    private Integer countAdult;

    @ExcelProperty("数量(幼体)")
    private Integer countJuvenile;

    @ExcelProperty("距离")
    private Double distanceMeasure;

    @ExcelProperty("行为类型")
    private String behaviorType;

    @ExcelProperty("风向")
    private String windDirection;

    @ExcelProperty("风速(m/s)")
    private BigDecimal windSpeed;

    @ExcelProperty("群体编号")
    private String groupCode;

    // 显式提供 getter/setter，避免编译阶段 Lombok 处理异常导致方法引用找不到

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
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

    public LocalDate getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getSampleCode() {
        return sampleCode;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public String getHabitatType() {
        return habitatType;
    }

    public void setHabitatType(String habitatType) {
        this.habitatType = habitatType;
    }

    public String getDisturbanceType() {
        return disturbanceType;
    }

    public void setDisturbanceType(String disturbanceType) {
        this.disturbanceType = disturbanceType;
    }

    public String getDisturbanceIntensity() {
        return disturbanceIntensity;
    }

    public void setDisturbanceIntensity(String disturbanceIntensity) {
        this.disturbanceIntensity = disturbanceIntensity;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getLatinName() {
        return latinName;
    }

    public void setLatinName(String latinName) {
        this.latinName = latinName;
    }

    public String getScientificName() {
        return scientificName;
    }

    public void setScientificName(String scientificName) {
        this.scientificName = scientificName;
    }

    public Integer getAnimalId() {
        return animalId;
    }

    public void setAnimalId(Integer animalId) {
        this.animalId = animalId;
    }

    public String getFamilyName() {
        return familyName;
    }

    public void setFamilyName(String familyName) {
        this.familyName = familyName;
    }

    public String getOrderName() {
        return orderName;
    }

    public void setOrderName(String orderName) {
        this.orderName = orderName;
    }

    public String getProtectionLevel() {
        return protectionLevel;
    }

    public void setProtectionLevel(String protectionLevel) {
        this.protectionLevel = protectionLevel;
    }

    public Integer getCountAdult() {
        return countAdult;
    }

    public void setCountAdult(Integer countAdult) {
        this.countAdult = countAdult;
    }

    public Integer getCountJuvenile() {
        return countJuvenile;
    }

    public void setCountJuvenile(Integer countJuvenile) {
        this.countJuvenile = countJuvenile;
    }

    public Double getDistanceMeasure() {
        return distanceMeasure;
    }

    public void setDistanceMeasure(Double distanceMeasure) {
        this.distanceMeasure = distanceMeasure;
    }

    public String getBehaviorType() {
        return behaviorType;
    }

    public void setBehaviorType(String behaviorType) {
        this.behaviorType = behaviorType;
    }

    public String getWindDirection() {
        return windDirection;
    }

    public void setWindDirection(String windDirection) {
        this.windDirection = windDirection;
    }

    public BigDecimal getWindSpeed() {
        return windSpeed;
    }

    public void setWindSpeed(BigDecimal windSpeed) {
        this.windSpeed = windSpeed;
    }

    public String getGroupCode() {
        return groupCode;
    }

    public void setGroupCode(String groupCode) {
        this.groupCode = groupCode;
    }

}
