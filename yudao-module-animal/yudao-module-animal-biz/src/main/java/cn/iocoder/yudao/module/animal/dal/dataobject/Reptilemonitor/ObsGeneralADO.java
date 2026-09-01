package cn.iocoder.yudao.module.animal.dal.dataobject.Reptilemonitor;

import lombok.*;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import org.apache.ibatis.type.Alias;

/**
 * 爬行动物监测-常规观测记录（表A） DO
 *
 * @author 芋道源码
 */
@TableName("reptile_obs_general_a")
@KeySequence("reptile_obs_general_a_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Alias("ReptileObsGeneralADO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ObsGeneralADO extends BaseDO {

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
     * 雌性数量
     */
    private Integer countFemale;
    /**
     * 雄性数量
     */
    private Integer countMale;
    /**
     * 幼体数量
     */
    private Integer countJuv;
    /**
     * 生境类型
     */
    private String habitatType;
    /**
     * 行为类型
     */
    private String behaviorType;
    /**
     * 备注
     */
    private String notes;
    /**
     * 备注附件
     */
    private String remarkMedia;

}