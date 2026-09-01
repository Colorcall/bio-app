package cn.iocoder.yudao.module.plant.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 最近监测活动 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantRecentActivityRespVO {

    @Schema(description = "记录ID", example = "1")
    private Long id;

    @Schema(description = "监测点位名称", example = "样地A")
    private String siteName;

    @Schema(description = "样方名称", example = "样方1")
    private String quadratName;

    @Schema(description = "监测类型", example = "tree")
    private String type;

    @Schema(description = "监测类型名称", example = "乔木层")
    private String typeName;

    @Schema(description = "监测时间")
    private LocalDateTime monitorTime;

    @Schema(description = "监测人员", example = "张三")
    private String monitorUser;

}
