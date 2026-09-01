package cn.iocoder.yudao.module.animal.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 动物监测统计概览 Response VO")
@Data
public class AnimalStatisticsOverviewRespVO {

    @Schema(description = "兽类监测记录数", example = "100")
    private Long mammalRecordCount;

    @Schema(description = "鸟类监测记录数", example = "200")
    private Long birdRecordCount;

    @Schema(description = "总记录数", example = "300")
    private Long totalRecords;

    @Schema(description = "兽类趋势（vs 上月）", example = "10.5")
    private Double mammalTrend;

    @Schema(description = "鸟类趋势（vs 上月）", example = "-5.2")
    private Double birdTrend;

    @Schema(description = "总记录趋势（vs 上月）", example = "8.3")
    private Double totalTrend;

}
