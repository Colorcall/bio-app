package cn.iocoder.yudao.module.animal.dal.dataobject.Amphibmonitor;

import lombok.*;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 两栖动物监测-常规观测记录（表A） DO
 *
 * @author 芋道源码
 */
@TableName("amphib_obs_general_a")
@KeySequence("amphib_obs_general_a_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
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
     * 成体数量
     */
    private Integer countAdult;
    /**
     * 亚成体数量
     */
    private Integer countSubadult;
    /**
     * 幼体数量
     */
    private Integer countLarva;
    /**
     * 蝌蚪数量
     */
    private Integer countTadpole;
    /**
     * 卵数量
     */
    private Integer countEgg;
    /**
     * 性别
     */
    private String sex;
    /**
     * 体长(cm)
     */
    private BigDecimal bodyLengthCm;
    /**
     * 体重(g)
     */
    private BigDecimal bodyWeightG;
    /**
     * 具体生境
     */
    private String microHabitat;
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