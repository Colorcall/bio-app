package cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import lombok.*;
import java.time.LocalTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 两栖动物监测-标记重捕记录（表B） DO
 *
 * @author 芋道源码
 */
@TableName("amphib_obs_mark_recap_b")
@KeySequence("amphib_obs_mark_recap_b_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ObsMarkRecapBDO extends BaseDO {

    /**
     * 记录ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(amphib_survey_event.id)
     */
    private Long eventId;
    /**
     * animal_id, ref bio_animals.animal_id
     */
    private Integer animalId;
    /**
     * 中文名
     */
    private String speciesCn;
    /**
     * 学名
     */
    private String speciesSci;
    /**
     * 性别
     */
    private String sex;
    /**
     * 标记号
     */
    private String markId;
    /**
     * 类型：初捕/重捕
     */
    private String captureType;
    /**
     * 重捕时间
     */
    @JsonFormat(pattern = "HH:mm:ss")
    @JsonSerialize(using = LocalTimeSerializer.class)
    @JsonDeserialize(using = LocalTimeDeserializer.class)
    private LocalTime recaptureTime;
    /**
     * 重捕-标记号
     */
    private String recapMarkId;
    /**
     * 捕获生境
     */
    private String habitatDetail;
    /**
     * 备注
     */
    private String notes;
    /**
     * 备注附件
     */
    private String remarkMedia;

}