package cn.iocoder.yudao.module.animal.dal.dataobject.mammalmonitor;

import lombok.*;
import java.util.*;
import java.time.LocalDateTime;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 兽类监测记录-物种明细 DO
 *
 * @author 芋道源码
 */
@TableName("mammal_monitor_record_species")
@KeySequence("mammal_monitor_record_species_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonitorRecordSpeciesDO extends BaseDO {

    /**
     * 明细ID
     */
    @TableId
    private Long id;
    /**
     * 关联主表ID(monitor_record_main.id)
     */
    private Long recordId;
    /**
     * 物种名
     */
    private String speciesName;
    /**
     * animal_id, ref bio_animals.animal_id
     */
    private Integer animalId;
    /**
     * 数量
     */
    private Integer individualCount;
    private Integer traceCount;
    /**
     * 样线起点海拔
     */
    private String coordinateElevationStartPointSpline;
    /**
     * 样线终点海拔
     */
    private String coordinateElevationEndPointSpline;
    /**
     * 沿样线长度/m
     */
    private String lengthAlongSample;
    /**
     * 痕迹类型
     */
    private String traceType;
    /**
     * 坡度
     */
    private String slope;
    /**
     * 坡向
     */
    private String slopeOrientation;
    /**
     * 坡位
     */
    private String slopePosition;
    /**
     * 优势树种
     */
    private String dominantTreeSpecies;
    /**
     * 森林年龄
     */
    private String forestAge;
    /**
     * 透视度
     */
    private String perspective;
    /**
     * 备注
     */
    private String remarks;
    /**
     * 物种明细多媒体附件(逗号分隔)
     */
    private String remarkMedia;

}