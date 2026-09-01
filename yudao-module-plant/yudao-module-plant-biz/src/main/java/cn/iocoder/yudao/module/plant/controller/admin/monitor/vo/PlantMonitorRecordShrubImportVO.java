package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 灌木层植物监测记录导入 VO
 */
@Schema(description = "管理后台 - 灌木层植物监测记录导入 VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class PlantMonitorRecordShrubImportVO extends PlantMonitorRecordImportVO {

    // ========== 植物信息 ==========
    
    @Schema(description = "中文名", requiredMode = Schema.RequiredMode.REQUIRED, example = "迎春花")
    @ExcelProperty(value = "中文名", index = 12)
    @NotNull(message = "中文名不能为空")
    private String plantChineseName;
    
    @Schema(description = "拉丁名", example = "Jasminum nudiflorum")
    @ExcelProperty(value = "拉丁名", index = 13)
    private String plantLatinName;
    
    // ========== 灌木层特有指标 ==========
    
    @Schema(description = "株丛数", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    @ExcelProperty(value = "株丛数", index = 14)
    @NotNull(message = "株丛数不能为空")
    private Integer clusterCount;

    @Schema(description = "最大基径(cm)", example = "8.5")
    @ExcelProperty(value = "最大基径(cm)", index = 15)
    private BigDecimal maxBaseDiameter;

    @Schema(description = "平均基径(cm)", example = "6.2")
    @ExcelProperty(value = "平均基径(cm)", index = 16)
    private BigDecimal avgBaseDiameter;

    @Schema(description = "盖度", example = "25.5")
    @ExcelProperty(value = "盖度", index = 17)
    private BigDecimal coverage;

    @Schema(description = "最大高度(m)", example = "3.2")
    @ExcelProperty(value = "最大高度(m)", index = 18)
    private BigDecimal maxHeight;

    @Schema(description = "平均高度(m)", example = "2.8")
    @ExcelProperty(value = "平均高度(m)", index = 19)
    private BigDecimal avgHeight;
    
    @Schema(description = "物候期", example = "开花期")
    @ExcelProperty(value = "物候期", index = 20)
    private String phenology;
    
    @Schema(description = "物种备注")
    @ExcelProperty(value = "物种备注", index = 21)
    private String speciesRemark;
    
    public PlantMonitorRecordShrubImportVO() {
        // 设置类型为灌木层(2)
        super.setType(2);
    }
}
