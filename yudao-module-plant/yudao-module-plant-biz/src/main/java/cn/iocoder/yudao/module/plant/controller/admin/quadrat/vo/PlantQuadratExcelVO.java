package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 植物样方 Excel VO
 */
@Data
public class PlantQuadratExcelVO {

    @ExcelProperty("编号")
    private Long id;

    @ExcelProperty("名称")
    private String name;

    @ExcelProperty("编码")
    private String code;

    @ExcelProperty("监测点位ID")
    private Long siteId;

    @ExcelProperty(value = "样方类型", converter = DictConvert.class)
    @DictFormat("plant_quadrat_type") // 对应字典类型
    private Integer type;

    @ExcelProperty("长度(m)")
    private Double length;

    @ExcelProperty("宽度(m)")
    private Double width;

    @ExcelProperty("面积(㎡)")
    private Double area;

    @ExcelProperty("描述")
    private String description;

    @ExcelProperty(value = "创建时间")
    private LocalDateTime createTime;

}
