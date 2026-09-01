package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * 植物样方 Base VO，提供给添加、修改、详细的子 VO 使用
 * 如果子 VO 存在差异的字段，请不要添加到这里，影响 Swagger 文档生成
 */
@Data
public class PlantQuadratBaseVO {

    @Schema(description = "样方名称", required = true, example = "北部灌木样方")
    @NotEmpty(message = "样方名称不能为空")
    private String name;

    @Schema(description = "样方类型", required = true, example = "2")
    @NotNull(message = "样方类型不能为空")
    private Integer type;

    @Schema(description = "长度(米)", required = true, example = "10.0")
    @NotNull(message = "长度不能为空")
    private Double length;

    @Schema(description = "宽度(米)", required = true, example = "10.0")
    @NotNull(message = "宽度不能为空")
    private Double width;

    @Schema(description = "面积(平方米)", example = "100.0")
    private Double area;

    @Schema(description = "监测点位ID", required = true, example = "1024")
    @NotNull(message = "监测点位不能为空")
    private Long siteId;

    @Schema(description = "描述", example = "位于监测点东北角的灌木样方")
    private String description;
    
    @Schema(description = "样方编码", required = true, example = "QD-001")
    @NotEmpty(message = "样方编码不能为空")
    private String code;

    // 显式 getters：用于在可能的注解处理异常下保证方法引用与调用可用
    public String getName() { return name; }
    public Integer getType() { return type; }
    public Double getLength() { return length; }
    public Double getWidth() { return width; }
    public Double getArea() { return area; }
    public Long getSiteId() { return siteId; }
    public String getDescription() { return description; }
    public String getCode() { return code; }

}
