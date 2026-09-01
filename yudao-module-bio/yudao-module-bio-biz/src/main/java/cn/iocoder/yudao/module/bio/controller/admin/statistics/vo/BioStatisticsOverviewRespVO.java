package cn.iocoder.yudao.module.bio.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 生物多样性统计概览 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BioStatisticsOverviewRespVO {

    @Schema(description = "植物物种数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "156")
    private Long plantCount;

    @Schema(description = "动物物种数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "89")
    private Long animalCount;

    @Schema(description = "真菌物种数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "45")
    private Long fungiCount;

    @Schema(description = "物种总数", requiredMode = Schema.RequiredMode.REQUIRED, example = "290")
    private Long totalSpecies;

    // ========== 植物监测数据 ==========
    @Schema(description = "植物监测点位数量", example = "25")
    private Long plantSiteCount;

    @Schema(description = "植物监测样方数量", example = "100")
    private Long plantQuadratCount;

    @Schema(description = "植物监测记录总数", example = "500")
    private Long plantRecordCount;

    @Schema(description = "植物监测趋势（ vs 上月）", example = "5.5")
    private Double plantTrend;

    // ========== 动物监测数据 ==========
    @Schema(description = "兽类监测记录数量", example = "120")
    private Long mammalRecordCount;

    @Schema(description = "鸟类监测记录数量", example = "350")
    private Long birdRecordCount;

    @Schema(description = "动物监测记录总数", example = "470")
    private Long animalRecordCount;

    @Schema(description = "兽类监测趋势（vs 上月）", example = "3.2")
    private Double mammalTrend;

    @Schema(description = "鸟类监测趋势（vs 上月）", example = "-1.5")
    private Double birdTrend;

    @Schema(description = "动物监测总趋势（vs 上月）", example = "2.1")
    private Double animalTotalTrend;

    // ========== 环境监测数据 ==========
    @Schema(description = "水质监测记录数量", example = "200")
    private Long waterQualityRecordCount;

    @Schema(description = "水文监测记录数量", example = "180")
    private Long hydrologyRecordCount;

    @Schema(description = "气象监测记录数量", example = "365")
    private Long meteorologyRecordCount;

    @Schema(description = "环境监测记录总数", example = "745")
    private Long envTotalRecords;

    @Schema(description = "环境监测站点数量", example = "15")
    private Long envStationCount;

    @Schema(description = "水质监测趋势（vs 上月）", example = "1.0")
    private Double waterQualityTrend;

    @Schema(description = "水文监测趋势（vs 上月）", example = "0.5")
    private Double hydrologyTrend;

    @Schema(description = "气象监测趋势（vs 上月）", example = "-0.8")
    private Double meteorologyTrend;

    @Schema(description = "环境监测总趋势（vs 上月）", example = "0.9")
    private Double envTotalTrend;

    // ========== WebGIS 数据 ==========
    @Schema(description = "WebGIS 图层数量", example = "30")
    private Long webgisLayerCount;

    @Schema(description = "WebGIS 数据源数量", example = "10")
    private Long webgisDatasourceCount;

}
