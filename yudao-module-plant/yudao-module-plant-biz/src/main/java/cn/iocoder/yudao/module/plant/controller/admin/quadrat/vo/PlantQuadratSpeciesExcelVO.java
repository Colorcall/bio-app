package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PlantQuadratSpeciesExcelVO {

    @ExcelProperty("编号")
    private Long id;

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

    @ExcelProperty("创建时间")
    private LocalDateTime createTime;
}
