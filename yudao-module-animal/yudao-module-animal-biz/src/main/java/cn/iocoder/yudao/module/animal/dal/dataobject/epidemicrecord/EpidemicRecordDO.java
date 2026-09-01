package cn.iocoder.yudao.module.animal.dal.dataobject.epidemicrecord;

import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalDate;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 疫源疫病监测记录 DO
 *
 * @author 芋道源码
 */
@TableName("bio_epidemic_record")
@KeySequence("bio_epidemic_record_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EpidemicRecordDO extends BaseDO {

    /**
     * 主键ID
     */
    @TableId
    private Long id;
    /**
     * 关联的监测站ID
     */
    private Long stationId;
    /**
     * 日期
     */
    private LocalDateTime monitorDate;
    /**
     * 物种名称
     */
    private String speciesName;
    /**
     * 种群数量
     */
    private Integer populationCount;
    /**
     * 经度
     */
    private BigDecimal longitude;
    /**
     * 纬度
     */
    private BigDecimal latitude;
    /**
     * 生态特征
     */
    private String ecoFeatures;
    /**
     * 监测人
     */
    private String monitorUser;
    /**
     * 巡护路线（观测点）
     */
    private String patrolRoute;
    /**
     * 备注
     */
    private String notes;
    /**
     * 图片视频等附件
     */
    private String attachmentUrls;

}