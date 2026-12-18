package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 植物信息分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class BioPlantsPageReqVO extends SpeciesCatalogQuery {
}
