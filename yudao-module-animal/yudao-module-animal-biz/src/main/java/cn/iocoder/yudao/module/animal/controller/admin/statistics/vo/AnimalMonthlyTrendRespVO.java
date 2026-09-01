package cn.iocoder.yudao.module.animal.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "管理后台 - 动物月度监测趋势 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnimalMonthlyTrendRespVO {

    @Schema(description = "月份列表", example = "[\"2025-01\", \"2025-02\", \"2025-03\"]")
    private List<String> months;

    @Schema(description = "兽类监测记录数量", example = "[10, 15, 20]")
    private List<Long> mammalRecords;

    @Schema(description = "鸟类监测记录数量", example = "[5, 8, 12]")
    private List<Long> birdRecords;

}
