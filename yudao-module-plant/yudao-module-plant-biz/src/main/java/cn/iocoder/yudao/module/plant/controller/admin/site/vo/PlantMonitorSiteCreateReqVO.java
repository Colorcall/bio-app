package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Schema(description = "管理后台 - 植物监测点位创建 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorSiteCreateReqVO extends PlantMonitorSiteBaseVO {

    @Schema(description = "样地面积", example = "400m²")
    private String plotArea;

}
