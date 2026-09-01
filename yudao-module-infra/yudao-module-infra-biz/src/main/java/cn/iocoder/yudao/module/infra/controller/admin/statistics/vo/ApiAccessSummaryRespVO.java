package cn.iocoder.yudao.module.infra.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "管理后台 - API访问统计摘要 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiAccessSummaryRespVO {

    @Schema(description = "按模块统计")
    private List<ModuleAccessItem> byModule;

    @Schema(description = "按星期统计")
    private List<DayAccessItem> byDay;

    @Schema(description = "总访问量")
    private Long totalCount;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModuleAccessItem {
        @Schema(description = "模块名称", example = "bio")
        private String module;

        @Schema(description = "模块显示名称", example = "生物多样性")
        private String moduleName;

        @Schema(description = "访问次数", example = "1000")
        private Long count;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DayAccessItem {
        @Schema(description = "星期", example = "Monday")
        private String day;

        @Schema(description = "星期显示名称", example = "周一")
        private String dayName;

        @Schema(description = "访问次数", example = "200")
        private Long count;
    }

}
