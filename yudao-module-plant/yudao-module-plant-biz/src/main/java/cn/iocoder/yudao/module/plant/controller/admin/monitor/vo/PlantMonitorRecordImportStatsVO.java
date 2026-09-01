package cn.iocoder.yudao.module.plant.controller.admin.monitor.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 植物监测记录导入统计 VO
 */
@Schema(description = "管理后台 - 植物监测记录导入统计 VO")
@Data
public class PlantMonitorRecordImportStatsVO {

    @Schema(description = "成功导入的样地数量", example = "1")
    private Integer siteCount;

    @Schema(description = "成功导入的样方数量", example = "1")
    private Integer quadratCount;

    @Schema(description = "成功导入的物种数量", example = "1")
    private Integer speciesCount;

    @Schema(description = "本次新建的监测记录数量", example = "3")
    private Integer newRecordCount;

    @Schema(description = "本次复用的已存在监测记录数量", example = "2")
    private Integer reusedRecordCount;

    @Schema(description = "本次实际新插入的物种条数", example = "8")
    private Integer newSpeciesCount;

    @Schema(description = "本次因重复被跳过的物种条数", example = "5")
    private Integer duplicateSpeciesCount;

    @Schema(description = "导入失败的监测记录数量", example = "1")
    private Integer failedRecordCount;

    @Schema(description = "导入失败的物种条数（估计值）", example = "3")
    private Integer failedSpeciesCount;
}
