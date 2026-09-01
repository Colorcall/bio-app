package cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鱼类监测-渔获物与生物学测量（表A） DO
 *
 * @author 芋道源码
 */
@TableName("fish_obs_adult_catch_a")
@KeySequence("fish_obs_adult_catch_a_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ObsAdultCatchADO extends BaseDO {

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
     * 渔具渔法
     */
    private String gearMethod;
    /**
     * 数量(尾)
     */
    private Integer count;
    /**
     * 总重量(g)
     */
    private BigDecimal weightTotalG;
    /**
     * 标本号
     */
    private String specimenNo;
    /**
     * 全长(mm)
     */
    private BigDecimal lengthTotalMm;
    /**
     * 体长(mm)
     */
    private BigDecimal lengthBodyMm;
    /**
     * 个体体重(g)
     */
    private BigDecimal weightBodyG;
    /**
     * 性别
     */
    private String sex;
    /**
     * 性腺成熟度(I-VI期)
     */
    private String maturityStage;
    /**
     * 肠管充塞度(0-5级)
     */
    private Integer intestineFullness;
    /**
     * 标本照片文件名
     */
    private String photoFile;
    /**
     * 分子材料编号
     */
    private String dnaSampleCode;
    /**
     * 备注
     */
    private String remark;
    /**
     * 备注附件（图片/视频URL）
     */
    private String remarkMedia;

}