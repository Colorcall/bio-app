package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.time.LocalDateTime;

@Schema(description = "管理后台 - 植物监测记录 Response VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorRecordRespVO extends PlantMonitorRecordBaseVO {

    @Schema(description = "编号", required = true, example = "1024")
    private Long id;

    @Schema(description = "创建时间", required = true)
    private LocalDateTime createTime;
    
    @Schema(description = "地点名称", example = "阳明山监测点")
    private String siteName;
    
    @Schema(description = "样方名称", example = "北部灌木样方")
    private String quadratName;
    
    @Schema(description = "样地编号(站点编码)", example = "SITE-001")
    private String sampleCode;
    // quadratCode/quadratSize/longitude/latitude/altitude 已在 BaseVO 中定义为字符串，
    // 这里不再重复定义，避免类型冲突。
    
    @Schema(description = "植物名称", example = "银杏")
    private String plantName;
    
    @Schema(description = "监测人员名称", example = "王五")
    private String monitorUserName;

    @Schema(description = "物种数量（来自从表统计）", example = "3")
    private Integer speciesCount;

    @Schema(description = "物种摘要（前3个中文名 + 剩余数量）", example = "白桦, 赤松, 落叶松 +2")
    private String speciesSummary;
}
