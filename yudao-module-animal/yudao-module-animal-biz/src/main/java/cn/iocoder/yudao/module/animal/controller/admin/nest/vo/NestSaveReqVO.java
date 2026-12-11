package cn.iocoder.yudao.module.animal.controller.admin.nest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import javax.validation.constraints.*;

@Schema(description = "管理后台 - 鸟巢档案新增/修改 Request VO")
@Data
public class NestSaveReqVO {

    @Schema(description = "编号", example = "1024")
    private Long id;

    @Schema(description = "巢编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "ZJ-001")
    @NotEmpty(message = "巢编号不能为空")
    private String nestCode;

    @Schema(description = "地点/监测点", requiredMode = Schema.RequiredMode.REQUIRED, example = "抓吉")
    @NotEmpty(message = "地点不能为空")
    private String location;

    @Schema(description = "巢类型（字典 animal_nest_type）", example = "1")
    private String nestType;

    @Schema(description = "经度", example = "131.123456")
    private BigDecimal longitude;

    @Schema(description = "纬度", example = "46.123456")
    private BigDecimal latitude;

    @Schema(description = "依托物（字典 animal_nest_support）", example = "1")
    private String supportType;

    @Schema(description = "巢距地高度(m)", example = "12.5")
    private BigDecimal height;

    @Schema(description = "人工巢搭建日期")
    private LocalDate installDate;

    @Schema(description = "巢况（字典 animal_nest_status）", example = "1")
    private String status;

    @Schema(description = "首次发现年度", example = "2020")
    private Integer firstFoundYear;

    @Schema(description = "巢址照片/附件列表")
    private List<String> attachmentUrls;

    @Schema(description = "备注", example = "备注信息")
    private String notes;

}
