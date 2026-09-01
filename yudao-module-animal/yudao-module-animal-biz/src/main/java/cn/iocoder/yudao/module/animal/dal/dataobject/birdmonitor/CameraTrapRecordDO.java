package cn.iocoder.yudao.module.animal.dal.dataobject.birdmonitor;

import lombok.*;
import java.util.*;
import java.time.LocalDate;
import java.time.LocalTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鸟类多样性观测-红外相机记录 DO
 *
 * @author 芋道源码
 */
@TableName("bird_camera_trap_record")
@KeySequence("bird_camera_trap_record_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CameraTrapRecordDO extends BaseDO {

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
     * 样点编号
     */
    private String samplePointCode;
    /**
     * 相机编号
     */
    private String cameraCode;
    /**
     * 安放日期
     */
    private LocalDate setupDate;
    /**
     * 回收日期
     */
    private LocalDate retrievalDate;
    /**
     * 相机工作状态
     */
    private String cameraStatus;
    /**
     * 照片/视频序号
     */
    private String mediaSequence;
    /**
     * 拍摄日期
     */
    private LocalDate captureDate;
    /**
     * 拍摄时间
     */
    private LocalTime captureTime;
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
     * 数量
     */
    private Integer count;
    /**
     * 行为类型
     */
    private String behaviorType;

}