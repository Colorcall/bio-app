package cn.iocoder.yudao.module.env.controller.admin.station.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 环境监测站点导入结果 VO")
@Data
public class EnvironmentalMonitoringStationImportRespVO {

    @Schema(description = "新建数量")
    private Integer createCount;

    @Schema(description = "更新数量")
    private Integer updateCount;

    @Schema(description = "失败数量")
    private Integer failureCount;

    @Schema(description = "警告或提示信息")
    private List<String> warnings;
}
