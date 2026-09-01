package cn.iocoder.yudao.module.bio.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "管理后台 - 保护级别分布统计 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BioProtectionLevelRespVO {

    @Schema(description = "保护级别统计列表")
    private List<ProtectionLevelItem> levels;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProtectionLevelItem {
        @Schema(description = "保护级别", example = "国家一级保护")
        private String level;

        @Schema(description = "数量", example = "12")
        private Long count;

        @Schema(description = "物种类型", example = "plant")
        private String speciesType;
    }

}
