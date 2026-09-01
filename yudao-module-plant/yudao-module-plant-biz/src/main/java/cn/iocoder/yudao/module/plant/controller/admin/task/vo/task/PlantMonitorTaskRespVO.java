package cn.iocoder.yudao.module.plant.controller.admin.task.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 植物监测任务 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorTaskRespVO extends PlantMonitorTaskBaseVO {

    @Schema(description = "编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long id;

    @Schema(description = "创建时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;
    
    @Schema(description = "监测点位名称", example = "林地观测点")
    private String siteName;
    
    @Schema(description = "样方名称", example = "1号乔木样方")
    private String quadratName;
    
    @Schema(description = "负责人名称", example = "张三")
    private String managerName;
    
    @Schema(description = "执行人员名称列表")
    private String executorNames;
    
    @Schema(description = "任务进度", example = "50")
    private Integer progress;

}
