package cn.iocoder.yudao.module.animal.controller.admin.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 最近动物监测活动 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnimalRecentActivityRespVO {

    @Schema(description = "记录 ID", example = "1")
    private Long id;

    @Schema(description = "监测地点名称", example = "样地 A")
    private String siteName;

    @Schema(description = "监测类型", example = "mammal")
    private String type;

    @Schema(description = "监测类型名称", example = "兽类")
    private String typeName;

    @Schema(description = "监测时间")
    private LocalDateTime monitorTime;

    @Schema(description = "监测人员", example = "张三")
    private String monitorUser;

}
