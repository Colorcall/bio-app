package cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor;

import lombok.*;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鸟类多样性观测-声纹记录 DO
 *
 * @author 芋道源码
 */
@TableName("bird_voiceprint_record")
@KeySequence("bird_voiceprint_record_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VoiceprintRecordDO extends BaseDO {

    /**
     * 记录ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(bird_observation_event.id)
     */
    private Long eventId;
    /**
     * 录音编号
     */
    private String recordingCode;
    /**
     * 录音文件URL
     */
    private String recordingUrl;
    /**
     * 录音时长(秒)
     */
    private Double recordingDurationSec;
    /**
     * 录音日期
     */
    private LocalDate recordDate;
    /**
     * 录音时间
     */
    private LocalTime recordTime;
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
     * 行为类型
     */
    private String behaviorType;
    /**
     * 数量
     */
    private Integer count;
    /**
     * 录音设备型号
     */
    private String deviceModel;
    /**
     * 备注
     */
    private String notes;

}
