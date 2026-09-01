package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Schema(description = "管理后台 - 植物监测点位分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantMonitorSitePageReqVO extends PageParam {

    @Schema(description = "名称", example = "阳明山监测点")
    private String name;

    @Schema(description = "编码", example = "SITE-001")
    private String code;

    @Schema(description = "监测类型：1-乔木层，2-灌木层，3-草本层", example = "1")
    private Integer type;
    
    // Explicit getters to ensure method references in Mapper compile correctly
    public String getName() {
        return this.name;
    }

    public String getCode() {
        return this.code;
    }
}
