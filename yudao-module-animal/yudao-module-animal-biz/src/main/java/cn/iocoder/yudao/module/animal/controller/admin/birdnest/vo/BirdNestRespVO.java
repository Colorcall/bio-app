package cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 鸟巢监测统计 Response VO")
@Data
@ExcelIgnoreUnannotated
public class BirdNestRespVO {

    @Schema(description = "编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @ExcelProperty("编号")
    private Long id;

    @Schema(description = "地点", requiredMode = Schema.RequiredMode.REQUIRED, example = "抓吉")
    @ExcelProperty("地点")
    private String location;

    @Schema(description = "监测年度", requiredMode = Schema.RequiredMode.REQUIRED, example = "2024")
    @ExcelProperty("监测年度")
    private Integer monitorYear;

    @Schema(description = "总巢数", requiredMode = Schema.RequiredMode.REQUIRED, example = "44")
    @ExcelProperty("总巢数")
    private Integer totalNests;

    @Schema(description = "营巢数", requiredMode = Schema.RequiredMode.REQUIRED, example = "35")
    @ExcelProperty("营巢数")
    private Integer activeNests;

    @Schema(description = "营巢率(%)", example = "79.55")
    @ExcelProperty("营巢率(%)")
    private BigDecimal nestingRate;

    @Schema(description = "幼鸟数", example = "97")
    @ExcelProperty("幼鸟数")
    private Integer chickCount;

    @Schema(description = "巢均幼鸟", example = "2.8")
    @ExcelProperty("巢均幼鸟")
    private BigDecimal avgChicksPerNest;

    @Schema(description = "冬季补充", example = "7")
    @ExcelProperty("冬季补充")
    private Integer winterSupplement;

    @Schema(description = "冬季营巢数", example = "6")
    @ExcelProperty("冬季营巢数")
    private Integer winterActiveNests;

    @Schema(description = "总巢数(累计)", example = "44")
    @ExcelProperty("总巢数(累计)")
    private Integer totalCumulativeNests;

    @Schema(description = "总营巢(累计)", example = "35")
    @ExcelProperty("总营巢(累计)")
    private Integer totalCumulativeActive;

    @Schema(description = "总营巢率(%)", example = "79.55")
    @ExcelProperty("总营巢率(%)")
    private BigDecimal totalNestingRate;

    @Schema(description = "附件列表")
    private List<String> attachmentUrls;

    @Schema(description = "备注", example = "备注信息")
    @ExcelProperty("备注")
    private String notes;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private java.time.LocalDateTime createTime;

}
