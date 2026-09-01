package cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor;

import lombok.*;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import org.apache.ibatis.type.Alias;

/**
 * 爬行动物监测-红外相机记录（表C） DO
 *
 * @author 芋道源码
 */
@TableName("reptile_camera_trap_c")
@KeySequence("reptile_camera_trap_c_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Alias("ReptileCameraTrapCDO")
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
     * 关联主表ID(reptile_survey_event.id)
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
     * 备注附件
     */
    private String remarkMedia;
    /**
     * 附件URLs(逗号分隔)
     */
    private String attachmentUrls;

}