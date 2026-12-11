package cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.util.*;
import java.time.LocalDate;
import javax.validation.constraints.*;

@Schema(description = "管理后台 - 单巢监测记录新增/修改 Request VO")
@Data
public class NestRecordSaveReqVO {

    @Schema(description = "编号", example = "1024")
    private Long id;

    @Schema(description = "所属鸟巢档案ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "所属鸟巢不能为空")
    private Long nestId;

    @Schema(description = "东方白鹳调查任务ID")
    private Long taskId;

    @Schema(description = "东方白鹳调查任务编号")
    private String taskCode;

    @Schema(description = "监测年度", requiredMode = Schema.RequiredMode.REQUIRED, example = "2024")
    @NotNull(message = "监测年度不能为空")
    private Integer monitorYear;

    @Schema(description = "监测日期")
    private LocalDate monitorDate;

    @Schema(description = "季节(breeding-繁殖季, winter-冬季)", example = "breeding")
    private String season;

    @Schema(description = "是否营巢（占用）", example = "true")
    private Boolean isOccupied;

    @Schema(description = "繁殖鸟种", example = "东方白鹳")
    private String species;

    @Schema(description = "产卵数", example = "4")
    private Integer eggCount;

    @Schema(description = "幼鸟/孵化数", example = "3")
    private Integer chickCount;

    @Schema(description = "出飞数", example = "3")
    private Integer fledgeCount;

    @Schema(description = "繁殖结果（字典 animal_breeding_result）", example = "1")
    private String breedingResult;

    @Schema(description = "监测人", example = "张三")
    private String observer;

    @Schema(description = "附件列表")
    private List<String> attachmentUrls;

    @Schema(description = "备注", example = "备注信息")
    private String notes;

}
