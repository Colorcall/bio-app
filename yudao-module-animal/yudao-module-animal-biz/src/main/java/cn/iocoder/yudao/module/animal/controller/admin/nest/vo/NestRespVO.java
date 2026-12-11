package cn.iocoder.yudao.module.animal.controller.admin.nest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 鸟巢档案 Response VO")
@Data
@ExcelIgnoreUnannotated
public class NestRespVO {

    @Schema(description = "编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @ExcelProperty("编号")
    private Long id;

    @Schema(description = "巢编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "ZJ-001")
    @ExcelProperty("巢编号")
    private String nestCode;

    @Schema(description = "地点/监测点", requiredMode = Schema.RequiredMode.REQUIRED, example = "抓吉")
    @ExcelProperty("地点")
    private String location;

    @Schema(description = "巢类型", example = "1")
    @ExcelProperty("巢类型")
    private String nestType;

    @Schema(description = "经度", example = "131.123456")
    @ExcelProperty("经度")
    private BigDecimal longitude;

    @Schema(description = "纬度", example = "46.123456")
    @ExcelProperty("纬度")
    private BigDecimal latitude;

    @Schema(description = "依托物", example = "1")
    @ExcelProperty("依托物")
    private String supportType;

    @Schema(description = "巢距地高度(m)", example = "12.5")
    @ExcelProperty("巢距地高度(m)")
    private BigDecimal height;

    @Schema(description = "人工巢搭建日期")
    @ExcelProperty("搭建日期")
    private LocalDate installDate;

    @Schema(description = "巢况", example = "1")
    @ExcelProperty("巢况")
    private String status;

    @Schema(description = "首次发现年度", example = "2020")
    @ExcelProperty("首次发现年度")
    private Integer firstFoundYear;

    @Schema(description = "巢址照片/附件列表")
    private List<String> attachmentUrls;

    @Schema(description = "备注", example = "备注信息")
    @ExcelProperty("备注")
    private String notes;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private java.time.LocalDateTime createTime;

}
