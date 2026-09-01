package cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;


@TableName("amphib_survey_event")
@KeySequence("amphib_survey_event_seq") 
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AmphibSurveyEventDO extends BaseDO {

    
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("survey_code")
    private String surveyCode;
    
    private String surveyType;
    
    private String siteName;
    
    private String sampleCode;
    
    private LocalDate surveyDate;
    
    private LocalTime startTime;
    
    private LocalTime endTime;
    
    private String observers;
    
    private String recorder;
    
    private BigDecimal gpsStartLat;
    
    private BigDecimal gpsStartLon;
    
    private BigDecimal gpsEndLat;
    
    private BigDecimal gpsEndLon;
    
    private BigDecimal altitudeM;
    
    private String weather;
    
    private BigDecimal airTempC;
    
    private BigDecimal humidityPercent;
    
    private BigDecimal waterTempC;
    
    private BigDecimal waterPh;
    
    private BigDecimal waterDepthCm;
    
    private String habitatType;
    
    private String shoreVegType;
    
    private String disturbance;
    
    private String remark;
    
    private String attachmentUrls;

}