package cn.iocoder.yudao.module.animal.controller.admin.epidemicstation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 疫源疫病监测站信息 Response VO")
@Data
@ExcelIgnoreUnannotated
public class EpidemicStationRespVO {

    @Schema(description = "监测站ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "14593")
    @ExcelProperty("监测站ID")
    private Long id;

    @Schema(description = "所属管理单位", example = "10068")
    @ExcelProperty("所属管理单位")
    private Long deptId;

    @Schema(description = "监测站名称(如：海吉管理站)", requiredMode = Schema.RequiredMode.REQUIRED, example = "张三")
    @ExcelProperty("监测站名称(如：海吉管理站)")
    private String stationName;

    @Schema(description = "监测站级别")
    @ExcelProperty("监测站级别")
    private String stationLevel;

    @Schema(description = "负责人")
    @ExcelProperty("负责人")
    private String principal;

    @Schema(description = "联系电话")
    @ExcelProperty("联系电话")
    private String contactPhone;

    @Schema(description = "备注")
    @ExcelProperty("备注")
    private String notes;

    @Schema(description = "图片视频等附件")
    private List<String> attachmentUrls;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @ExcelProperty("创建时间")
    private LocalDateTime createTime;

}