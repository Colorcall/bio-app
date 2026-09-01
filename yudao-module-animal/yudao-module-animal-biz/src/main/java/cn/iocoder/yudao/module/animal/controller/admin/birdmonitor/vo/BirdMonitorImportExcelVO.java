package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import com.alibaba.excel.annotation.ExcelProperty;

@Schema(description = "管理后台 - 鸟类监测 Excel 导入 VO")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BirdMonitorImportExcelVO {

    // === 主表 (Event) ===
    @ExcelProperty(value = "日期", index = 0)
    private String eventDate;

    @ExcelProperty(value = "观测/记录者", index = 1)
    private String observer;

    @ExcelProperty(value = "地点名称", index = 2)
    private String locationName;

    @ExcelProperty(value = "经度", index = 3)
    private Double longitude;

    @ExcelProperty(value = "纬度", index = 4)
    private Double latitude;
    
    @ExcelProperty(value = "海拔", index = 5)
    private Double altitude;

    @ExcelProperty(value = "天气", index = 6)
    private String weather;
    
    @ExcelProperty(value = "温度", index = 7)
    private Double temperature;

    @ExcelProperty(value = "观测目标", index = 8)
    private String observationGoal;

    @ExcelProperty(value = "观测方法", index = 9)
    private String observationMethod;

    @ExcelProperty(value = "观测报告ID", index = 10)
    private String reportId;

    @ExcelProperty(value = "备注", index = 11)
    private String notes;

    // === 子表 (SurveyDetail - 样点/样线详情) ===
    // 这里为了简化，我们把 Excel 的每一行看作一个“样点/样线记录”
    // 包含物种信息

    @ExcelProperty(value = "样方/线/点编号", index = 12)
    private String sampleCode;

    @ExcelProperty(value = "生境类型", index = 13)
    private String habitatType;
    
    @ExcelProperty(value = "人为干扰类型", index = 14)
    private String disturbanceType;

    @ExcelProperty(value = "开始时间", index = 15)
    private String startTime; // 格式 HH:mm:ss

    @ExcelProperty(value = "结束时间", index = 16)
    private String endTime;

    @ExcelProperty(value = "种名(中文)", index = 17)
    private String scientificName;

    @ExcelProperty(value = "拉丁名", index = 18)
    private String latinName;

    @ExcelProperty(value = "目", index = 19)
    private String orderName;

    @ExcelProperty(value = "科", index = 20)
    private String familyName;

    @ExcelProperty(value = "数量(成体)", index = 21)
    private Integer countAdult;

    @ExcelProperty(value = "数量(幼体)", index = 22)
    private Integer countJuvenile;

    @ExcelProperty(value = "距离", index = 23)
    private Double distanceMeasure;

    @ExcelProperty(value = "行为类型", index = 24)
    private String behaviorType;

    // 显式提供 getter/setter，避免编译阶段 Lombok 处理异常导致方法引用找不到

    public String getEventDate() {
        return eventDate;
    }

    public void setEventDate(String eventDate) {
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

    public String getScientificName() {
        return scientificName;
    }

    public void setScientificName(String scientificName) {
        this.scientificName = scientificName;
    }

    public String getLatinName() {
        return latinName;
    }

    public void setLatinName(String latinName) {
        this.latinName = latinName;
    }

    public String getOrderName() {
        return orderName;
    }

    public void setOrderName(String orderName) {
        this.orderName = orderName;
    }

    public String getFamilyName() {
        return familyName;
    }

    public void setFamilyName(String familyName) {
        this.familyName = familyName;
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

}
