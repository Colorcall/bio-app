package cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor;

import lombok.*;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.*;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;

/**
 * 爬行动物监测-标记重捕记录（表B） DO
 *
 * @author 芋道源码
 */
@TableName("reptile_obs_recapture_b")
@KeySequence("reptile_obs_recapture_b_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ObsRecaptureBDO extends BaseDO {

    /**
     * 记录ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(reptile_survey_event.id)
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
     * 生境类型
     */
    private String habitatType;
    /**
     * 是否重捕(0否1是)
     */
    private Boolean isRecapture;
    /**
     * 重捕时间
     */
    @JsonFormat(pattern = "HH:mm:ss")
    @JsonSerialize(using = LocalTimeSerializer.class)
    @JsonDeserialize(using = LocalTimeDeserializer.class)
    private LocalTime recapTime;
    /**
     * 重捕-标记号
     */
    private String recapMarkId;
    /**
     * 重捕-生境
     */
    private String recapHabitat;
    /**
     * 备注
     */
    private String notes;
    /**
     * 备注附件
     */
    private String remarkMedia;

}