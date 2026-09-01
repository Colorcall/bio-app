package cn.iocoder.yudao.module.webgis.biz.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - WebGIS统计概览 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebGISStatisticsOverviewRespVO {

    @Schema(description = "图层数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "15")
    private Long layerCount;

    @Schema(description = "数据源数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "3")
    private Long datasourceCount;

    @Schema(description = "地图配置数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "5")
    private Long mapConfigCount;

}
