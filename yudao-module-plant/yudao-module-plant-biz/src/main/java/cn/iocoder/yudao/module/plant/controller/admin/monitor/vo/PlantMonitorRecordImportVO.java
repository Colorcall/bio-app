package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 植物监测记录导入 VO - 单表导入基础类
 */
@Schema(description = "管理后台 - 植物监测记录导入 VO")
@Data
@ExcelIgnoreUnannotated // 未添加@ExcelProperty的字段不进行导入
public class PlantMonitorRecordImportVO {

    // ========== 基础信息 ==========
    
    @Schema(description = "地点名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "西山森林公园")
    @ExcelProperty(value = "地点名称", index = 0)
    @NotNull(message = "地点名称不能为空")
    private String location;
    
    @Schema(description = "样地编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "XS001")
    @ExcelProperty(value = "样地编号", index = 1)
    @NotNull(message = "样地编号不能为空")
    private String sampleCode;

    @Schema(description = "样地面积", example = "400m²")
    @ExcelProperty(value = "样地面积", index = 2)
    private String plotArea;

    @Schema(description = "样方编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "XS001-Q01")
    @ExcelProperty(value = "样方编号", index = 3)
    @NotNull(message = "样方编号不能为空")
    private String quadratCode;
    
    @Schema(description = "样方长×宽", requiredMode = Schema.RequiredMode.REQUIRED, example = "20×20")
    @ExcelProperty(value = "样方长×宽", index = 4)
    @NotNull(message = "样方长×宽不能为空")
    private String quadratSize;
    
    // ========== 地理信息 ==========
    
    @Schema(description = "经度", requiredMode = Schema.RequiredMode.REQUIRED, example = "116.407400")
    @ExcelProperty(value = "经度", index = 5)
    @NotNull(message = "经度不能为空")
    private BigDecimal longitude;
    
    @Schema(description = "纬度", requiredMode = Schema.RequiredMode.REQUIRED, example = "39.904200")
    @ExcelProperty(value = "纬度", index = 6)
    @NotNull(message = "纬度不能为空")
    private BigDecimal latitude;
    
    @Schema(description = "海拔", example = "50.00")
    @ExcelProperty(value = "海拔", index = 7)
    private BigDecimal altitude;
    
    @Schema(description = "天气", example = "晴朗")
    @ExcelProperty(value = "天气", index = 8)
    private String weather;
    
    
    // ========== 调查信息 ==========
    
    @Schema(description = "调查日期", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty(value = "调查日期", index = 9)
    @DateTimeFormat("yyyy-MM-dd")
    @NotNull(message = "调查日期不能为空")
    private LocalDateTime surveyDate;
    
    @Schema(description = "调查人员", requiredMode = Schema.RequiredMode.REQUIRED, example = "张三")
    @ExcelProperty(value = "调查人员", index = 10)
    @NotNull(message = "调查人员不能为空")
    private String surveyPerson;
    
    @Schema(description = "记录备注")
    @ExcelProperty(value = "记录备注", index = 11)
    private String remark;
    
    // ========== 系统字段 (不用于Excel导入导出) ==========
    
    @Schema(description = "监测类型", hidden = true)
    private Integer type;
    
    // 设置默认监测类型的方法，由子类重写
    public void setType(Integer type) {
        this.type = type;
    }
    
    public Integer getType() {
        return this.type;
    }

}
