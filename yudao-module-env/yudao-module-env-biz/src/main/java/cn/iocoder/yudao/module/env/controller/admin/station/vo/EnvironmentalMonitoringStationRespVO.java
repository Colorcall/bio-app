package cn.iocoder.yudao.module.env.controller.admin.station.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import cn.iocoder.yudao.framework.excel.core.annotations.DictFormat;
import cn.iocoder.yudao.framework.excel.core.convert.DictConvert;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 环境监测站点 Response VO")
@Data
public class EnvironmentalMonitoringStationRespVO {

    @Schema(description = "站点ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @ExcelProperty("编号")
    private Long id;

    @Schema(description = "站点名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "北京环境监测站1号")
    @ExcelProperty("站点名称")
    private String name;

    @Schema(description = "建设单位", example = "北京市朝阳区")
    @ExcelProperty("位置")
    @ColumnWidth(20)
    private String location;

    @Schema(description = "监测站类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "空气质量监测")
    @ExcelProperty("监测站类型")
    private String stationType;

    @Schema(description = "维修次数", example = "2")
    @ExcelProperty("维修次数")
    private Integer maintenanceFrequency;

    @Schema(description = "使用日期", example = "2024-01-15")
    @ExcelProperty("使用日期")
    @DateTimeFormat("yyyy-MM-dd")
    private LocalDate usageDate;

    @Schema(description = "附属物", example = "温度传感器、湿度传感器")
    @ExcelProperty("附属物")
    @ColumnWidth(25)
    private String attachment;

    @Schema(description = "经度", example = "116.4074")
    @ExcelProperty("经度")
    private BigDecimal longitude;

    @Schema(description = "纬度", example = "39.9042")
    @ExcelProperty("纬度")
    private BigDecimal latitude;

    @Schema(description = "状态(0:停用 1:启用)", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @ExcelProperty(value = "状态", converter = DictConvert.class)
    @DictFormat("common_status")
    private Integer status;

    @Schema(description = "备注", example = "主要监测PM2.5和PM10")
    @ExcelProperty("备注")
    @ColumnWidth(20)
    private String remark;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    @ColumnWidth(20)
    private LocalDateTime createTime;

}
