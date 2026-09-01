package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - 植物样方导出 Request VO")
@Data
public class PlantQuadratExportReqVO {

    @Schema(description = "样方名称", example = "北部灌木样方")
    private String name;

    @Schema(description = "样方类型", example = "2")
    private Integer type;

    @Schema(description = "监测点位ID", example = "1024")
    private Long siteId;

}
