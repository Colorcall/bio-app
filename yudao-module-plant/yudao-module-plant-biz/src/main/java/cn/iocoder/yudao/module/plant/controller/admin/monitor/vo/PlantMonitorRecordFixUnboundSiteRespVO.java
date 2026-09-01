package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 监测记录未绑定样地修复 Response VO")
@Data
public class PlantMonitorRecordFixUnboundSiteRespVO {

    @Schema(description = "扫描到的未绑定记录数量", example = "120")
    private Integer scannedCount;

    @Schema(description = "成功修复(绑定)的记录数量", example = "100")
    private Integer fixedCount;

    @Schema(description = "跳过数量（如缺 placeCode/type 等）", example = "20")
    private Integer skippedCount;

    @Schema(description = "本次是否 dryRun", example = "false")
    private Boolean dryRun;

}
