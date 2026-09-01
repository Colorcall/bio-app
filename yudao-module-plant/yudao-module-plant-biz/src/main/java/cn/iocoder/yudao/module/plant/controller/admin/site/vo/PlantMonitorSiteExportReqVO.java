package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - 植物监测点位导出 Request VO")
@Data
public class PlantMonitorSiteExportReqVO {

    @Schema(description = "名称", example = "阳明山监测点")
    private String name;

    @Schema(description = "编码", example = "SITE-001")
    private String code;

    @Schema(description = "监测类型：1-乔木层，2-灌木层，3-草本层", example = "1")
    private Integer type;

    @Schema(description = "编号列表", example = "[1024, 2048]")
    private List<Long> ids;
    
    // Explicit getters to ensure method references in Mapper compile correctly
    public String getName() {
        return this.name;
    }

    public String getCode() {
        return this.code;
    }

    public Integer getType() {
        return this.type;
    }

    public List<Long> getIds() {
        return this.ids;
    }
}
