package cn.iocoder.yudao.module.env.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 最近环境监测活动 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvRecentActivityRespVO {

    @Schema(description = "记录 ID", example = "1")
    private Long id;

    @Schema(description = "监测站点名称", example = "水质监测站 A")
    private String siteName;

    @Schema(description = "监测类型", example = "water_quality")
    private String type;

    @Schema(description = "监测类型名称", example = "水质监测")
    private String typeName;

    @Schema(description = "监测时间")
    private LocalDateTime monitorTime;

}
