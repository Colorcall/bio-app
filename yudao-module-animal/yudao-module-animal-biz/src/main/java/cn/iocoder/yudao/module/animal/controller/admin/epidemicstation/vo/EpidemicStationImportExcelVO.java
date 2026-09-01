package cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo;

import lombok.*;
import com.alibaba.excel.annotation.ExcelProperty;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EpidemicStationImportExcelVO {

    @ExcelProperty(value = "监测站名称", index = 0)
    private String stationName;

    @ExcelProperty(value = "监测站级别", index = 1)
    private String stationLevel;

    @ExcelProperty(value = "负责人", index = 2)
    private String principal;

    @ExcelProperty(value = "联系电话", index = 3)
    private String contactPhone;

    @ExcelProperty(value = "备注", index = 4)
    private String notes;

}
