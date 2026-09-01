package cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor;

import lombok.*;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鱼类监测-标记重捕（表D） DO
 *
 * @author 芋道源码
 */
@TableName("fish_obs_mark_recap_d")
@KeySequence("fish_obs_mark_recap_d_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ObsMarkRecapDDO extends BaseDO {

    /**
     * 记录ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(fish_survey_event.id)
     */
    private Long eventId;
    /**
     * 标记号/牌号
     */
    private String tagCode;
    /**
     * 类型：放流/回捕
     */
    private String actionType;
    /**
     * animal_id, ref bio_animals.animal_id
     */
    private Integer animalId;
    /**
     * 中文名
     */
    private String chineseName;
    /**
     * 学名
     */
    private String scientificName;
    /**
     * 放流数量
     */
    private Integer releaseCount;
    /**
     * 放流时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime releaseTime;
    /**
     * 捕捞总数
     */
    private Integer captureTotalCount;
    /**
     * 捕捞时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime captureTime;
    /**
     * 重捕标记数量
     */
    private Integer recaptureMarkedCount;
    /**
     * 备注
     */
    private String notes;
    /**
     * 备注附件（图片/视频URL）
     */
    private String remarkMedia;

}