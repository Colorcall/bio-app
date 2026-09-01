package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 植物监测记录树结构 VO
 */
@Schema(description = "管理后台 - 植物监测记录树结构 VO")
@Data
public class PlantMonitorRecordTreeVO {

    @Schema(description = "节点ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private String id;

    @Schema(description = "节点名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "某监测点位")
    private String name;

    @Schema(description = "节点类型：site-监测点位，quadrat-样方，plant-植物", requiredMode = Schema.RequiredMode.REQUIRED, example = "site")
    private String type;

    @Schema(description = "真实ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    private Long realId;
    
    @Schema(description = "监测数据数量", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    private Integer recordCount;
    
    @Schema(description = "监测记录数据", requiredMode = Schema.RequiredMode.REQUIRED)
    private PlantMonitorRecordRespVO record;

    @Schema(description = "子节点", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<PlantMonitorRecordTreeVO> children;

}
