package cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 爬行动物监测-调查活动主表（A/B/C公共信息） DO
 *
 * @author 芋道源码
 */
@TableName("reptile_survey_event")
@KeySequence("reptile_survey_event_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReptileSurveyEventDO extends BaseDO {

    /**
     * 调查活动ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("survey_code")
    private String surveyCode;
    /**
     * 调查类型：样线法/样方法/标记重捕/红外相机
     */
    private String surveyType;
    /**
     * 观测样地名称
     */
    private String siteName;
    /**
     * 样线/样方/陷阱编号
     */
    private String sampleCode;
    /**
     * 日期
     */
    private LocalDate surveyDate;
    /**
     * 起始时间
     */
    private LocalTime startTime;
    /**
     * 结束时间
     */
    private LocalTime endTime;
    /**
     * 观测者
     */
    private String observers;
    /**
     * 记录者
     */
    private String recorder;
    /**
     * 纬度 (起点/中心点)
     */
    @TableField("gps_start_lat")
    private BigDecimal gpsStartLat;
    /**
     * 经度 (起点/中心点)
     */
    @TableField("gps_start_lon")
    private BigDecimal gpsStartLon;
    /**
     * 终点 纬度(样线法)
     */
    @TableField("gps_end_lat")
    private BigDecimal gpsEndLat;
    /**
     * 终点 经度(样线法)
     */
    @TableField("gps_end_lon")
    private BigDecimal gpsEndLon;
    /**
     * 海拔(m)
     */
    private BigDecimal altitudeM;
    /**
     * 样线长度(m)
     */
    private BigDecimal transectLengthM;
    /**
     * 样线宽度(m)
     */
    private BigDecimal transectWidthM;
    /**
     * 天气状况
     */
    private String weather;
    /**
     * 气温(℃)
     */
    private BigDecimal airTempC;
    /**
     * 风力
     */
    private String windLevel;
    /**
     * 人为干扰类型和程度
     */
    private String disturbance;
    /**
     * 水温(℃)
     */
    private BigDecimal waterTempC;
    /**
     * pH值
     */
    private BigDecimal waterPh;
    /**
     * 水深(m)
     */
    private BigDecimal waterDepthM;
    /**
     * 岸边植被类型
     */
    @TableField("shore_veg")
    private String shoreVeg;
    /**
     * 备注
     */
    @TableField("remark")
    private String remark;
    /**
     * 附件URLs(逗号分隔)
     */
    private String attachmentUrls;

}