package cn.iocoder.yudao.module.bio.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 生物媒体统计概览 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BioMediaStatisticsOverviewRespVO {

    @Schema(description = "植物图片数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "156")
    private Long plantPicCount;

    @Schema(description = "真菌图片数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "45")
    private Long fungiPicCount;

    @Schema(description = "动物图片数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "89")
    private Long animalPicCount;

    @Schema(description = "动物视频数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "12")
    private Long animalVideoCount;
}
