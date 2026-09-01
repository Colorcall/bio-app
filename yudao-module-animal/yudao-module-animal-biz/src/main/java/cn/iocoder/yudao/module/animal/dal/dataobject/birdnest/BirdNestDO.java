package cn.iocoder.yudao.module.animal.dal.dataobject.birdnest;

import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鸟巢监测统计 DO
 *
 * @author Antigravity
 */
@TableName("animal_bird_nest")
@KeySequence("animal_bird_nest_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BirdNestDO extends BaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 地点
     */
    private String location;
    /**
     * 监测年度
     */
    private Integer monitorYear;
    /**
     * 总巢数
     */
    private Integer totalNests;
    /**
     * 营巢数
     */
    private Integer activeNests;
    /**
     * 营巢率(%)
     */
    private BigDecimal nestingRate;
    /**
     * 幼鸟数
     */
    private Integer chickCount;
    /**
     * 巢均幼鸟
     */
    private BigDecimal avgChicksPerNest;
    /**
     * 冬季补充
     */
    private Integer winterSupplement;
    /**
     * 冬季营巢数
     */
    private Integer winterActiveNests;
    /**
     * 总巢数(累计)
     */
    private Integer totalCumulativeNests;
    /**
     * 总营巢(累计)
     */
    private Integer totalCumulativeActive;
    /**
     * 总营巢率(%)
     */
    private BigDecimal totalNestingRate;
    /**
     * 附件列表
     */
    private String attachmentUrls;
    /**
     * 备注
     */
    private String notes;

}
