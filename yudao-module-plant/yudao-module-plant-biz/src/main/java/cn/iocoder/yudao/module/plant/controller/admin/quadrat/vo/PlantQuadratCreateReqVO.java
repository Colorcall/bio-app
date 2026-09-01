package cn.iocoder.yudao.module.plant.controller.admin.quadrat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Schema(description = "管理后台 - 植物样方创建 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PlantQuadratCreateReqVO extends PlantQuadratBaseVO {

}
