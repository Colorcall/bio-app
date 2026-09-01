package cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor;

import lombok.*;
import java.util.*;
import java.time.LocalDateTime;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鸟类多样性观测-鸟体测量数据 DO
 *
 * @author 芋道源码
 */
@TableName("bird_measurement")
@KeySequence("bird_measurement_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasurementDO extends BaseDO {

    /**
     * 测量ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(bird_observation_event.id)
     */
    private Long eventId;
    /**
     * 采集编号
     */
    private String collectionCode;
    /**
     * 采集方式
     */
    private String collectionMethod;
    /**
     * 拉丁名
     */
    private String latinName;
    /**
     * 种名
     */
    private String scientificName;
    /**
     * animal_id, ref bio_animals.animal_id
     */
    private Integer animalId;
    /**
     * 科
     */
    private String familyName;
    /**
     * 目
     */
    private String orderName;
    /**
     * 性别
     */
    private String sex;
    /**
     * 成幼
     */
    private String ageClass;
    /**
     * 体重 (g)
     */
    private Double weightG;
    /**
     * 全长 (cm)
     */
    private Double totalLengthCm;
    /**
     * 尾长 (cm)
     */
    private Double tailLengthCm;
    /**
     * 翅长 (cm)
     */
    private Double wingLengthCm;
    /**
     * 跗跖长 (cm)
     */
    private Double tarsusLengthCm;
    /**
     * 喙长 (cm)
     */
    private Double billLengthCm;
    /**
     * 虹膜颜色
     */
    private String irisColor;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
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