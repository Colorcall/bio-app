package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 监测记录未绑定样地修复 Request VO")
@Data
public class PlantMonitorRecordFixUnboundSiteReqVO {

    @Schema(description = "监测类型：1-乔木层，2-灌木层，3-草本层；为空则修复全部", example = "1")
    private Integer type;

    @Schema(description = "本次最多修复多少条记录，默认 500", example = "500")
    private Integer limit;

    @Schema(description = "是否仅统计不落库，默认 false", example = "false")
    private Boolean dryRun;

}
