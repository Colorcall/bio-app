package cn.iocoder.yudao.module.plant.controller.admin.site.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;

/**
 * 植物监测点位 Base VO，提供给添加、修改、详细的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class PlantMonitorSiteBaseVO {

    @Schema(description = "名称", required = true, example = "阳明山监测点")
    @NotEmpty(message = "名称不能为空")
    private String name;

    @Schema(description = "编码", required = true, example = "SITE-001")
    @NotEmpty(message = "编码不能为空")
    private String code;

    @Schema(description = "监测类型：1-乔木层，2-灌木层，3-草本层", example = "1")
    private Integer type;

    @Schema(description = "地点名称", example = "东北林业大学实验林场")
    private String placeName;

    @Schema(description = "样地编号", example = "STUDY-SITE-001")
    private String placeCode;

    @Schema(description = "经度", example = "116.123456")
    private Double longitude;

    @Schema(description = "纬度", example = "39.987654")
    private Double latitude;

    @Schema(description = "海拔(米)", example = "800.5")
    private Double altitude;

    @Schema(description = "描述", example = "阳明山国家森林公园西北部监测点")
    private String description;

}
