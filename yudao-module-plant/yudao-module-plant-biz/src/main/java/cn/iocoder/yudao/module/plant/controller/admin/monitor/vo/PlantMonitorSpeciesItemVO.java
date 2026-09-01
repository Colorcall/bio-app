package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 物种数据项（前端 speciesData 的元素）
 * 支持三种监测类型的公共与特有字段
 */
@Data
public class PlantMonitorSpeciesItemVO {

    @Schema(description = "物种行ID（从表主键）")
    private Long id;

    @Schema(description = "植物ID，可为空，允许手动输入模式")
    private Integer plantId;

    @Schema(description = "植物中文名（冗余存储）")
    private String plantNameCn;

    @Schema(description = "植物拉丁名（冗余存储；当无 plantId 时必填)")
    private String plantNameLat;

    // 乔木层
    private Integer count;                 // 株数
    private BigDecimal dbh;                // 胸径(cm)
    private BigDecimal height;             // 高度(m)
    private BigDecimal branchHeight;       // 枝下高(m)
    private BigDecimal crownLength;        // 冠幅长(cm)
    private BigDecimal crownWidth;         // 冠幅宽(cm)

    // 灌木层
    private Integer clusterCount;          // 丛数
    private BigDecimal maxBaseDiameter;    // 最大基径(cm)
    private BigDecimal avgBaseDiameter;    // 平均基径(cm)
    private BigDecimal coverage;           // 盖度(%) 也用于草本
    private BigDecimal maxHeight;          // 最大高度(m) 也用于草本
    private BigDecimal avgHeight;          // 平均高度(m) 也用于草本

    // 草本层
    private BigDecimal density;            // 密度(株/㎡)
    private BigDecimal abundance;          // 多度(%)

    // 通用
    private String phenology;              // 物候
    private String photoName;              // 照片名称
    private String remark;                 // 备注
}
