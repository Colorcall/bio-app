package cn.iocoder.yudao.module.env.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 环境监测统计概览 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvStatisticsOverviewRespVO {

    @Schema(description = "水质监测记录数", example = "100")
    private Long waterQualityRecordCount;

    @Schema(description = "水文监测记录数", example = "200")
    private Long hydrologyRecordCount;

    @Schema(description = "气象监测记录数", example = "300")
    private Long meteorologyRecordCount;

    @Schema(description = "总记录数", example = "600")
    private Long totalRecords;

    @Schema(description = "监测站点总数", example = "50")
    private Long stationCount;

    @Schema(description = "水质监测趋势（vs 上月）", example = "10.5")
    private Double waterQualityTrend;

    @Schema(description = "水文监测趋势（vs 上月）", example = "-5.2")
    private Double hydrologyTrend;

    @Schema(description = "气象监测趋势（vs 上月）", example = "8.3")
    private Double meteorologyTrend;

    @Schema(description = "总记录趋势（vs 上月）", example = "7.5")
    private Double totalTrend;

}
