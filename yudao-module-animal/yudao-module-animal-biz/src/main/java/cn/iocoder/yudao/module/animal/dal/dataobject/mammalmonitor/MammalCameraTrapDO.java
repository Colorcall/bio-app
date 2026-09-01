package cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.*;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 兽类监测-红外相机记录 DO
 *
 * @author 芋道源码
 */
@TableName("mammal_camera_trap")
@KeySequence("mammal_camera_trap_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MammalCameraTrapDO extends BaseDO {

    /**
     * 记录ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(monitor_record_main.id)
     */
    private Long recordId;
    /**
     * 相机号
     */
    private String cameraCode;
    /**
     * 文件名
     */
    private String fileName;
    /**
     * 文件类型
     */
    private String fileType;
    /**
     * 创建时间/拍摄时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", shape = JsonFormat.Shape.STRING)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    private LocalDateTime shootTime;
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
     * 数量
     */
    private Integer count;
    /**
     * 行为类型
     */
    private String behaviorType;
    /**
     * 是否有效
     */
    private String isEffective;
    /**
     * 备注
     */
    private String notes;
    /**
     * 附件URLs(逗号分隔)
     */
    private String attachmentUrls;

}
