package cn.iocoder.yudao.module.plant.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 植物监测统计概览 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantStatisticsOverviewRespVO {

    @Schema(description = "监测点位数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "12")
    private Long siteCount;

    @Schema(description = "样方数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "48")
    private Long quadratCount;

    @Schema(description = "乔木层监测记录数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "156")
    private Long treeRecordCount;

    @Schema(description = "灌木层监测记录数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "89")
    private Long shrubRecordCount;

    @Schema(description = "草本层监测记录数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "234")
    private Long herbRecordCount;

    @Schema(description = "监测记录总数", requiredMode = Schema.RequiredMode.REQUIRED, example = "479")
    private Long totalRecords;

    @Schema(description = "乔木层趋势（vs 上月）", example = "10.5")
    private Double treeTrend;

    @Schema(description = "灌木层趋势（vs 上月）", example = "-5.2")
    private Double shrubTrend;

    @Schema(description = "草本层趋势（vs 上月）", example = "8.3")
    private Double herbTrend;

    @Schema(description = "总记录趋势（vs 上月）", example = "7.5")
    private Double totalTrend;

}
