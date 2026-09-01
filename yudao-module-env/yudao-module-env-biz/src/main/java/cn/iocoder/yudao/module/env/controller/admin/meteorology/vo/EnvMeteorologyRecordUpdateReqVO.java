package cn.iocoder.yudao.module.env.controller.admin.meteorology.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class EnvMeteorologyRecordUpdateReqVO extends EnvMeteorologyRecordBaseVO {
    @Schema(description = "ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "ID 不能为空")
    private Long id;
}
