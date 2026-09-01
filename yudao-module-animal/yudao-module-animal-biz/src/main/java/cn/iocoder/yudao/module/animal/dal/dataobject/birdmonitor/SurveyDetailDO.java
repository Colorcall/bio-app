package cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor;

import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鸟类多样性观测-样点/样线/分区观测细节 DO
 *
 * @author 芋道源码
 */
@TableName("bird_survey_detail")
@KeySequence("bird_survey_detail_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SurveyDetailDO extends BaseDO {

    /**
     * 细节ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(bird_observation_event.id)
     */
    private Long eventId;
    /**
     * 样方/线/点编号
     */
    private String sampleCode;
    /**
     * 生境类型
     */
    private String habitatType;
    /**
     * 人为干扰类型
     */
    private String disturbanceType;
    /**
     * 人为干扰强度
     */
    private String disturbanceIntensity;
    /**
     * 开始时间
     */
    private LocalTime startTime;
    /**
     * 结束时间
     */
    private LocalTime endTime;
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
     * 保护级别
     */
    private String protectionLevel;
    /**
     * 数量（成体）
     */
    private Integer countAdult;
    /**
     * 数量（幼体）
     */
    private Integer countJuvenile;
    /**
     * 距离信息
     */
    private Double distanceMeasure;
    /**
     * 行为类型
     */
    private String behaviorType;
    /**
     * 风向
     */
    private String windDirection;
    /**
     * 风速(m/s)
     */
    private BigDecimal windSpeed;
    /**
     * 群体编号
     */
    private String groupCode;

}