package cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo;

import lombok.*;
import com.alibaba.excel.annotation.ExcelProperty;
import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BirdNestImportExcelVO {

    @ExcelProperty(value = "地点", index = 0)
    private String location;

    @ExcelProperty(value = "监测年度", index = 1)
    private Integer monitorYear;

    @ExcelProperty(value = "总巢数", index = 2)
    private Integer totalNests;

    @ExcelProperty(value = "营巢数", index = 3)
    private Integer activeNests;

    @ExcelProperty(value = "幼鸟数", index = 4)
    private Integer chickCount;

    @ExcelProperty(value = "冬季补充", index = 5)
    private Integer winterSupplement;

    @ExcelProperty(value = "冬季营巢数", index = 6)
    private Integer winterActiveNests;

    @ExcelProperty(value = "备注", index = 7)
    private String notes;

}
