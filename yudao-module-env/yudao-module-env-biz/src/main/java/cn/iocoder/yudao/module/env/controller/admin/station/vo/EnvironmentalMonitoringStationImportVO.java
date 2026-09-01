package cn.iocoder.yudao.module.env.controller.admin.station.vo;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "管理后台 - 环境监测站点导入 VO")
@Data
@ExcelIgnoreUnannotated
public class EnvironmentalMonitoringStationImportVO {

    @ExcelProperty(value = "站点名称", index = 0)
    private String name;

    @ExcelProperty(value = "位置", index = 1)
    private String location;

    // 监测类型仅支持：水质监测、水文监测、气象监测
    @ExcelProperty(value = "监测类型（仅限：水质监测、水文监测、气象监测）", index = 2)
    private String stationType;

    @ExcelProperty(value = "维修次数", index = 3)
    private Integer maintenanceFrequency;

    @ExcelProperty(value = "使用日期", index = 4)
    private LocalDate usageDate;

    @ExcelProperty(value = "附属物", index = 5)
    private String attachment;

    @ExcelProperty(value = "经度", index = 6)
    private BigDecimal longitude;

    @ExcelProperty(value = "纬度", index = 7)
    private BigDecimal latitude;

    @ExcelProperty(value = "状态", index = 8)
    private Integer status;

    @ExcelProperty(value = "备注", index = 9)
    private String remark;
}
