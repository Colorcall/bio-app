package cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;

/**
 * 两栖动物监测-红外相机记录（表C） DO
 *
 * @author 芋道源码
 */
@TableName("amphib_camera_trap_c")
@KeySequence("amphib_camera_trap_c_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CameraTrapCDO extends BaseDO {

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
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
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
     * 是否有效
     */
    private String isEffective;
    /**
     * 备注
     */
    private String notes;
    /**
     * 备注附件
     */
    private String remarkMedia;
    /**
     * 附件URLs(逗号分隔)
     */
    private String attachmentUrls;

}