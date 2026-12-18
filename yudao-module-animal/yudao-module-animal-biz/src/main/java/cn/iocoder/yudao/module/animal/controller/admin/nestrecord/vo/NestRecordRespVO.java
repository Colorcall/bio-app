package cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.time.LocalDate;
import com.alibaba.excel.annotation.*;

@Schema(description = "管理后台 - 单巢监测记录 Response VO")
@Data
@ExcelIgnoreUnannotated
public class NestRecordRespVO {

    @Schema(description = "编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @ExcelProperty("编号")
    private Long id;

    @Schema(description = "所属鸟巢档案ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Long nestId;

    @Schema(description = "东方白鹳调查任务ID")
    private Long taskId;

    @Schema(description = "东方白鹳调查任务编号")
    @ExcelProperty("任务编号")
    private String taskCode;

    @Schema(description = "巢编号（冗余展示）", example = "ZJ-001")
    @ExcelProperty("巢编号")
    private String nestCode;

    @Schema(description = "地点（冗余展示）", example = "抓吉")
    @ExcelProperty("地点")
    private String location;

    @Schema(description = "监测年度", requiredMode = Schema.RequiredMode.REQUIRED, example = "2024")
    @ExcelProperty("监测年度")
    private Integer monitorYear;

    @Schema(description = "监测日期")
    @ExcelProperty("监测日期")
    private LocalDate monitorDate;

    @Schema(description = "季节(breeding-繁殖季, winter-冬季)", example = "breeding")
    @ExcelProperty("季节")
    private String season;

    @Schema(description = "是否营巢（占用）", example = "true")
    @ExcelProperty("是否营巢")
    private Boolean isOccupied;

    @Schema(description = "繁殖鸟种", example = "东方白鹳")
    @ExcelProperty("繁殖鸟种")
    private String species;

    @Schema(description = "产卵数", example = "4")
    @ExcelProperty("产卵数")
    private Integer eggCount;

    @Schema(description = "幼鸟/孵化数", example = "3")
    @ExcelProperty("幼鸟数")
    private Integer chickCount;

    @Schema(description = "出飞数", example = "3")
    @ExcelProperty("出飞数")
    private Integer fledgeCount;

    @Schema(description = "繁殖结果", example = "1")
    @ExcelProperty("繁殖结果")
    private String breedingResult;

    @Schema(description = "监测人", example = "张三")
    @ExcelProperty("监测人")
    private String observer;

    @Schema(description = "附件列表")
    private List<String> attachmentUrls;

    @Schema(description = "备注", example = "备注信息")
    @ExcelProperty("备注")
    private String notes;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private java.time.LocalDateTime createTime;

}
