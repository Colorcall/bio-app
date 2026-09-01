package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = false)
public class PlantQuadratSpeciesImportExcelVO {

    @ExcelProperty("样方编号")
    private Long quadratId;

    @ExcelProperty("类型")
    private Integer type;

    @ExcelProperty("植物ID")
    private Integer plantId;

    @ExcelProperty("中文名")
    private String plantNameCn;

    @ExcelProperty("拉丁名")
    private String plantNameLat;

    @ExcelProperty("备注")
    private String remark;
}
