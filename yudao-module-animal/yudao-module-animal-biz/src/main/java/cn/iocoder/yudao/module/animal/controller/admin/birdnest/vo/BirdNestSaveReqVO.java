package cn.iocoder.yudao.module.animal.controller.admin.birdnest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import javax.validation.constraints.*;

@Schema(description = "管理后台 - 鸟巢监测统计新增/修改 Request VO")
@Data
public class BirdNestSaveReqVO {

    @Schema(description = "编号", example = "1024")
    private Long id;

    @Schema(description = "地点", requiredMode = Schema.RequiredMode.REQUIRED, example = "抓吉")
    @NotEmpty(message = "地点不能为空")
    private String location;

    @Schema(description = "监测年度", requiredMode = Schema.RequiredMode.REQUIRED, example = "2024")
    @NotNull(message = "监测年度不能为空")
    private Integer monitorYear;

    @Schema(description = "总巢数", requiredMode = Schema.RequiredMode.REQUIRED, example = "44")
    @NotNull(message = "总巢数不能为空")
    private Integer totalNests;

    @Schema(description = "营巢数", requiredMode = Schema.RequiredMode.REQUIRED, example = "35")
    @NotNull(message = "营巢数不能为空")
    private Integer activeNests;

    @Schema(description = "营巢率(%)", example = "79.55")
    private BigDecimal nestingRate;

    @Schema(description = "幼鸟数", example = "97")
    private Integer chickCount;

    @Schema(description = "巢均幼鸟", example = "2.8")
    private BigDecimal avgChicksPerNest;

    @Schema(description = "冬季补充", example = "7")
    private Integer winterSupplement;

    @Schema(description = "冬季营巢数", example = "6")
    private Integer winterActiveNests;

    @Schema(description = "总巢数(累计)", example = "44")
    private Integer totalCumulativeNests;

    @Schema(description = "总营巢(累计)", example = "35")
    private Integer totalCumulativeActive;

    @Schema(description = "总营巢率(%)", example = "79.55")
    private BigDecimal totalNestingRate;

    @Schema(description = "附件列表")
    private List<String> attachmentUrls;

    @Schema(description = "备注", example = "备注信息")
    private String notes;

}
