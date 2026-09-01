package cn.iocoder.yudao.module.shuizhi.controller.admin.waterquality.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class WaterQualityRecordUpdateReqVO extends WaterQualityRecordBaseVO {

    @Schema(description = "主键", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "主键不能为空")
    private Long id;
}
