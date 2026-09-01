package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 草本层植物监测记录导入 VO
 */
@Schema(description = "管理后台 - 草本层植物监测记录导入 VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class PlantMonitorRecordHerbImportVO extends PlantMonitorRecordImportVO {

    // ========== 植物信息 ==========
    
    @Schema(description = "中文名", requiredMode = Schema.RequiredMode.REQUIRED, example = "狗尾草")
    @ExcelProperty(value = "中文名", index = 12)
    @NotNull(message = "中文名不能为空")
    private String plantChineseName;
    
    @Schema(description = "拉丁名", example = "Setaria viridis")
    @ExcelProperty(value = "拉丁名", index = 13)
    private String plantLatinName;
    
    // ========== 草本层特有指标 ==========
    
    @Schema(description = "密度", example = "120")
    @ExcelProperty(value = "密度", index = 14)
    private Integer density;

    @Schema(description = "盖度", example = "15.3")
    @ExcelProperty(value = "盖度", index = 15)
    private BigDecimal coverage;

    @Schema(description = "多度", example = "3")
    @ExcelProperty(value = "多度", index = 16)
    private Integer abundance;

    @Schema(description = "最大高度", example = "25.0")
    @ExcelProperty(value = "最大高度", index = 17)
    private BigDecimal maxHeight;

    @Schema(description = "平均高度", example = "20.0")
    @ExcelProperty(value = "平均高度", index = 18)
    private BigDecimal avgHeight;
    
    @Schema(description = "物候期", example = "抽穗期")
    @ExcelProperty(value = "物候期", index = 19)
    private String phenology;
    
    @Schema(description = "物种备注")
    @ExcelProperty(value = "物种备注", index = 20)
    private String speciesRemark;
    
    public PlantMonitorRecordHerbImportVO() {
        // 设置类型为草本层(3)
        super.setType(3);
    }
}
