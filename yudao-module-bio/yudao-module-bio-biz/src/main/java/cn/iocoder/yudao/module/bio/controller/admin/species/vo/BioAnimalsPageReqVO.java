package cn.iocoder.yudao.module.bio.controller.admin.species.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Schema(description = "管理后台 - 动物信息分页 Request VO")
@Data
@EqualsAndHashCode(callSuper = true)
public class BioAnimalsPageReqVO extends SpeciesCatalogQuery {
}
