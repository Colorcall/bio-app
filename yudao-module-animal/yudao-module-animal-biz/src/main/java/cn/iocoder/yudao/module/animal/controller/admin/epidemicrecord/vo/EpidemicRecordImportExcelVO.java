package cn.iocoder.yudao.module.animal.controller.admin.epidemicrecord.vo;

import lombok.*;
import com.alibaba.excel.annotation.ExcelProperty;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EpidemicRecordImportExcelVO {

    @ExcelProperty(value = "监测站名称", index = 0)
    private String stationName;

    @ExcelProperty(value = "日期(yyyy-MM-dd)", index = 1)
    @com.alibaba.excel.annotation.format.DateTimeFormat("yyyy-MM-dd")
    private LocalDateTime monitorDate;

    @ExcelProperty(value = "物种名称", index = 2)
    private String speciesName;

    @ExcelProperty(value = "种群数量", index = 3)
    private Integer populationCount;

    @ExcelProperty(value = "经度", index = 4)
    private BigDecimal longitude;

    @ExcelProperty(value = "纬度", index = 5)
    private BigDecimal latitude;

    @ExcelProperty(value = "生态特征", index = 6)
    private String ecoFeatures;

    @ExcelProperty(value = "监测人", index = 7)
    private String monitorUser;

    @ExcelProperty(value = "巡查路线", index = 8)
    private String patrolRoute;

    @ExcelProperty(value = "备注", index = 9)
    private String notes;

}
