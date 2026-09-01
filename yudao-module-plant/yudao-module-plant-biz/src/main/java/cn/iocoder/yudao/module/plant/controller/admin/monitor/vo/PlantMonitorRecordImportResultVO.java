package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 植物监测记录导入结果 VO
 */
@Schema(description = "管理后台 - 植物监测记录导入结果 VO")
@Data
public class PlantMonitorRecordImportResultVO {

    @Schema(description = "导入统计信息")
    private PlantMonitorRecordImportStatsVO stats;

    @Schema(description = "导入过程中产生的警告信息")
    private List<String> warnings;
}
