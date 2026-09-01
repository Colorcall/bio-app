package cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鱼类监测-早期资源（鱼卵仔鱼，表B） DO
 *
 * @author 芋道源码
 */
@TableName("fish_obs_early_resource_b")
@KeySequence("fish_obs_early_resource_b_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ObsEarlyResourceBDO extends BaseDO {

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
     * 采样位点
     */
    private String sectionPosition;
    /**
     * 水层
     */
    private String waterLayer;
    /**
     * 水深(m)
     */
    private BigDecimal waterDepthM;
    /**
     * 网口流速(m/s)
     */
    private BigDecimal flowVelocityMS;
    /**
     * 网口倾角(°)
     */
    private BigDecimal netAngleDeg;
    /**
     * 采样持续时间(min)
     */
    private BigDecimal durationMin;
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
     * 鱼卵数
     */
    private Integer eggCount;
    /**
     * 仔鱼数
     */
    private Integer larvaCount;
    /**
     * 稚鱼数
     */
    private Integer juvenileCount;
    /**
     * 发育期描述
     */
    private String devStage;
    /**
     * 备注
     */
    private String remark;
    /**
     * 备注附件（图片/视频URL）
     */
    private String remarkMedia;

}