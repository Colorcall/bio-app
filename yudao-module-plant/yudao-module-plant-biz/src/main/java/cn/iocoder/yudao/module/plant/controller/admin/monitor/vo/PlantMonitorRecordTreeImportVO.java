package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 乔木层植物监测记录导入 VO
 */
@Schema(description = "管理后台 - 乔木层植物监测记录导入 VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class PlantMonitorRecordTreeImportVO extends PlantMonitorRecordImportVO {

    // ========== 植物信息 ==========
    
    @Schema(description = "中文名", requiredMode = Schema.RequiredMode.REQUIRED, example = "榆树")
    @ExcelProperty(value = "中文名", index = 12)
    @NotNull(message = "中文名不能为空")
    private String plantChineseName;
    
    @Schema(description = "拉丁名", example = "Ulmus pumila")
    @ExcelProperty(value = "拉丁名", index = 13)
    private String plantLatinName;
    
    // ========== 乔木层特有指标 ==========
    
    @Schema(description = "株数", requiredMode = Schema.RequiredMode.REQUIRED, example = "5")
    @ExcelProperty(value = "株数", index = 14)
    @NotNull(message = "株数不能为空")
    private Integer count;

    @Schema(description = "胸径(cm)", requiredMode = Schema.RequiredMode.REQUIRED, example = "20.5")
    @ExcelProperty(value = "胸径(cm)", index = 15)
    @NotNull(message = "胸径不能为空")
    private BigDecimal dbh;

    @Schema(description = "高度(m)", requiredMode = Schema.RequiredMode.REQUIRED, example = "15.2")
    @ExcelProperty(value = "高度(m)", index = 16)
    @NotNull(message = "高度不能为空")
    private BigDecimal height;

    @Schema(description = "枝下高(m)", example = "3.5")
    @ExcelProperty(value = "枝下高(m)", index = 17)
    private BigDecimal branchHeight;

    @Schema(description = "冠幅长(cm)", example = "420")
    @ExcelProperty(value = "冠幅长(cm)", index = 18)
    private BigDecimal crownLength;

    @Schema(description = "冠幅宽(cm)", example = "380")
    @ExcelProperty(value = "冠幅宽(cm)", index = 19)
    private BigDecimal crownWidth;

    @Schema(description = "物候期", example = "叶期")
    @ExcelProperty(value = "物候期", index = 20)
    private String phenology;

    @Schema(description = "物种备注")
    @ExcelProperty(value = "物种备注", index = 21)
    private String speciesRemark;
    
    public PlantMonitorRecordTreeImportVO() {
        // 设置类型为乔木层(1)
        super.setType(1);
    }

}
