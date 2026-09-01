package cn.iocoder.yudao.module.plant.controller.admin.task.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 植物监测任务 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorTaskRespVO extends PlantMonitorTaskBaseVO {

    @Schema(description = "编号", required = true, example = "1024")
    private Long id;

    @Schema(description = "创建时间", required = true)
    private LocalDateTime createTime;

    @Schema(description = "状态", required = true, example = "1")
    private Integer status;

    @Schema(description = "站点名称", example = "阳明山监测点")
    private String siteName;

    @Schema(description = "样方名称", example = "北部灌木样方")
    private String quadratName;

    @Schema(description = "负责人名称", example = "张三")
    private String responsibleUserName;
}
