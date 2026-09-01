package cn.iocoder.yudao.module.animal.controller.admin.birdmonitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 鸟类监测导出 VO（主表 + 鸟体测量数据）")
public class BirdMeasurementExportExcelVO {

    // ========== 主表字段 ==========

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

    // ========== 鸟体测量字段（MeasurementDO） ==========

    @ExcelProperty("采集编号")
    private String collectionCode;

    @ExcelProperty("采集方式")
    private String collectionMethod;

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

    @ExcelProperty("性别")
    private String sex;

    @ExcelProperty("成幼")
    private String ageClass;

    @ExcelProperty("体重(g)")
    private Double weightG;

    @ExcelProperty("全长(cm)")
    private Double totalLengthCm;

    @ExcelProperty("尾长(cm)")
    private Double tailLengthCm;

    @ExcelProperty("翅长(cm)")
    private Double wingLengthCm;

    @ExcelProperty("跗跖长(cm)")
    private Double tarsusLengthCm;

    @ExcelProperty("喙长(cm)")
    private Double billLengthCm;

    @ExcelProperty("虹膜颜色")
    private String irisColor;

    // ========== getter/setter ==========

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

    public String getCollectionCode() {
        return collectionCode;
    }

    public void setCollectionCode(String collectionCode) {
        this.collectionCode = collectionCode;
    }

    public String getCollectionMethod() {
        return collectionMethod;
    }

    public void setCollectionMethod(String collectionMethod) {
        this.collectionMethod = collectionMethod;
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

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }

    public String getAgeClass() {
        return ageClass;
    }

    public void setAgeClass(String ageClass) {
        this.ageClass = ageClass;
    }

    public Double getWeightG() {
        return weightG;
    }

    public void setWeightG(Double weightG) {
        this.weightG = weightG;
    }

    public Double getTotalLengthCm() {
        return totalLengthCm;
    }

    public void setTotalLengthCm(Double totalLengthCm) {
        this.totalLengthCm = totalLengthCm;
    }

    public Double getTailLengthCm() {
        return tailLengthCm;
    }

    public void setTailLengthCm(Double tailLengthCm) {
        this.tailLengthCm = tailLengthCm;
    }

    public Double getWingLengthCm() {
        return wingLengthCm;
    }

    public void setWingLengthCm(Double wingLengthCm) {
        this.wingLengthCm = wingLengthCm;
    }

    public Double getTarsusLengthCm() {
        return tarsusLengthCm;
    }

    public void setTarsusLengthCm(Double tarsusLengthCm) {
        this.tarsusLengthCm = tarsusLengthCm;
    }

    public Double getBillLengthCm() {
        return billLengthCm;
    }

    public void setBillLengthCm(Double billLengthCm) {
        this.billLengthCm = billLengthCm;
    }

    public String getIrisColor() {
        return irisColor;
    }

    public void setIrisColor(String irisColor) {
        this.irisColor = irisColor;
    }

}

