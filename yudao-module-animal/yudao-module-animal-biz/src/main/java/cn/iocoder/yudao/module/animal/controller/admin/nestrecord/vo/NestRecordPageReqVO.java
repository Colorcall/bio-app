package cn.iocoder.yudao.module.animal.controller.admin.nestrecord.vo;

import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;
import cn.iocoder.yudao.framework.common.pojo.PageParam;

@Schema(description = "管理后台 - 单巢监测记录分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class NestRecordPageReqVO extends PageParam {

    @Schema(description = "所属鸟巢档案ID", example = "1")
    private Long nestId;

    @Schema(description = "监测年度", example = "2024")
    private Integer monitorYear;

    @Schema(description = "繁殖鸟种", example = "东方白鹳")
    private String species;

    @Schema(description = "繁殖结果", example = "1")
    private String breedingResult;

}
