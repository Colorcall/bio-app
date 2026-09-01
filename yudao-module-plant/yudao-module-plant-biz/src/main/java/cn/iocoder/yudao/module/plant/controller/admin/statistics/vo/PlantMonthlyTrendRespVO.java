package cn.iocoder.yudao.module.plant.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "管理后台 - 月度监测趋势 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantMonthlyTrendRespVO {

    @Schema(description = "月份列表", example = "[\"2025-01\", \"2025-02\", \"2025-03\"]")
    private List<String> months;

    @Schema(description = "乔木层记录数量", example = "[10, 15, 20]")
    private List<Long> treeRecords;

    @Schema(description = "灌木层记录数量", example = "[5, 8, 12]")
    private List<Long> shrubRecords;

    @Schema(description = "草本层记录数量", example = "[20, 25, 30]")
    private List<Long> herbRecords;

}
