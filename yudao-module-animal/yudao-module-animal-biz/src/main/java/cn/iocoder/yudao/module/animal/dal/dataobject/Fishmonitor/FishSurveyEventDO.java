package cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鱼类监测-调查活动主表（A/B/C/D公共表头与环境参数） DO
 *
 * @author 芋道源码
 */
@TableName("fish_survey_event")
@KeySequence("fish_survey_event_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FishSurveyEventDO extends BaseDO {

    /**
     * 调查活动ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("survey_code")
    private String surveyCode;
    /**
     * 调查类型：渔获物/早期资源/声呐/标记重捕
     */
    private String surveyType;
    /**
     * 水体名称
     */
    private String waterBody;
    /**
     * 断面/样点名称
     */
    private String sectionName;
    /**
     * 日期
     */
    private LocalDate surveyDate;
    /**
     * 开始时间
     */
    private LocalTime timeStart;
    /**
     * 观测人员
     */
    private String observers;
    /**
     * 纬度
     */
    private BigDecimal gpsLat;
    /**
     * 经度
     */
    private BigDecimal gpsLon;
    /**
     * 海拔(m)
     */
    private BigDecimal altitudeM;
    /**
     * 天气
     */
    private String weather;
    /**
     * 水温(℃)
     */
    private BigDecimal waterTempC;
    /**
     * pH值
     */
    private BigDecimal phValue;
    /**
     * 溶氧量(mg/L)
     */
    private BigDecimal doValue;
    /**
     * 透明度(cm)
     */
    private BigDecimal transparencyCm;
    /**
     * 电导率(µs/cm)
     */
    private BigDecimal conductivityUsCm;
    /**
     * 底质类型
     */
    private String substrateType;
    /**
     * 生境/干扰描述
     */
    private String habitatDesc;
    /**
     * 备注
     */
    private String remark;
    /**
     * 附件URLs(逗号分隔)
     */
    private String attachmentUrls;

}