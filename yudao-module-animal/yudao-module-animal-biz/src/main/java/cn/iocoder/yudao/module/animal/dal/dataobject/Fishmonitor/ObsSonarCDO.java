package cn.iocoder.yudao.module.animal.dal.dataobject.Fishmonitor;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鱼类监测-声呐探测（表C） DO
 *
 * @author 芋道源码
 */
@TableName("fish_obs_sonar_c")
@KeySequence("fish_obs_sonar_c_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ObsSonarCDO extends BaseDO {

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
     * 探测时间点
     */
    private LocalTime timePoint;
    /**
     * 终点纬度
     */
    private BigDecimal latEnd;
    /**
     * 终点经度
     */
    private BigDecimal lonEnd;
    /**
     * 水深(m)
     */
    private BigDecimal waterDepthM;
    /**
     * 探测宽度(m)
     */
    private BigDecimal detectWidthM;
    /**
     * 探测到的信号/尾数
     */
    private Integer fishCountEcho;
    /**
     * 备注
     */
    private String remark;
    /**
     * 备注附件（图片/视频URL）
     */
    private String remarkMedia;

}