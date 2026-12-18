package cn.iocoder.yudao.module.animal.dal.dataobject.nest;

import lombok.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.*;
import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;

/**
 * 鸟巢档案 DO
 *
 * 一巢一档，记录单个鸟巢的固定属性（跨年度持久身份）
 *
 * @author Antigravity
 */
@TableName("animal_nest")
@KeySequence("animal_nest_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NestDO extends BaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 巢编号（地点内唯一，如 ZJ-001）
     */
    private String nestCode;
    /**
     * 地点/监测点
     */
    private String location;
    /**
     * 巢类型（字典 animal_nest_type）
     */
    private String nestType;
    /**
     * 经度
     */
    private BigDecimal longitude;
    /**
     * 纬度
     */
    private BigDecimal latitude;
    /**
     * 依托物（字典 animal_nest_support）
     */
    private String supportType;
    /**
     * 巢距地高度(m)
     */
    private BigDecimal height;
    /**
     * 人工巢搭建日期
     */
    private LocalDate installDate;
    /**
     * 巢况（字典 animal_nest_status）
     */
    private String status;
    /**
     * 首次发现年度
     */
    private Integer firstFoundYear;
    /**
     * 巢址照片/附件
     */
    private String attachmentUrls;
    /**
     * 备注
     */
    private String notes;

}
